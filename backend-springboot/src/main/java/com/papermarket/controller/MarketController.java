package com.papermarket.controller;

import com.papermarket.entity.Candle;
import com.papermarket.common.MarketListener;
import com.papermarket.service.MarketService;
import com.papermarket.dto.Views;

import jakarta.annotation.PreDestroy;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

@RestController
@RequestMapping("/api/v1/market")
public class MarketController {
    private static final long TICKER_FLUSH_MS = 1_000;
    private static final long DEPTH_FLUSH_MS = 500;
    private static final long TRADE_FLUSH_MS = 250;
    private static final int MAX_STREAMS_PER_IP = 8;
    private static final int MAX_STREAMS_TOTAL = 5_000;

    private final MarketService market;
    private final JsonMapper json;
    private final Map<String, Integer> openStreams = new ConcurrentHashMap<>();
    private final AtomicInteger totalStreams = new AtomicInteger();
    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(2, r -> {
        Thread thread = new Thread(r, "market-sse");
        thread.setDaemon(true);
        return thread;
    });

    public MarketController(MarketService market, JsonMapper json) {
        this.market = market;
        this.json = json;
    }

    @PreDestroy
    public void shutdown() {
        scheduler.shutdownNow();
    }

    @GetMapping(value = "/stream/prices", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Object stream(@RequestParam(value = "symbol", required = false) String symbolParam,
                         HttpServletRequest request, HttpServletResponse response) {
        String tracker = tracker(request);
        int fromIp = openStreams.getOrDefault(tracker, 0);
        if (fromIp >= MAX_STREAMS_PER_IP || totalStreams.get() >= MAX_STREAMS_TOTAL) {
            return ResponseEntity.status(429).contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("code", "TOO_MANY_STREAMS", "message", "Too many open price streams"));
        }
        openStreams.put(tracker, fromIp + 1);
        totalStreams.incrementAndGet();

        response.setHeader("Cache-Control", "no-cache, no-transform");
        response.setHeader("Connection", "keep-alive");
        response.setHeader("X-Accel-Buffering", "no");

        SseEmitter emitter = new SseEmitter(0L);
        String focus = symbolParam != null && !symbolParam.isBlank() ? market.normalizeSymbol(symbolParam) : null;
        if (focus != null) {
            market.ensureDetail(focus);
        }
        StreamClient client = new StreamClient(emitter, tracker, focus);
        emitter.onCompletion(client::cleanup);
        emitter.onTimeout(client::cleanup);
        emitter.onError(error -> client.cleanup());
        market.addListener(client);
        client.start();
        return emitter;
    }

    @GetMapping("/tickers")
    public List<Views.Ticker> tickers() {
        return market.getAllTickers();
    }

    @GetMapping("/status")
    public Map<String, Object> status() {
        return market.getStatus();
    }

    @GetMapping("/depth")
    public Views.DepthView depth(@RequestParam(value = "symbol", defaultValue = "BTC") String symbol) {
        market.ensureDetail(symbol);
        String normalized = market.normalizeSymbol(symbol);
        Views.DepthView depth = market.getDepth(symbol);
        return depth != null ? depth : new Views.DepthView(normalized, List.of(), List.of(), System.currentTimeMillis());
    }

    @GetMapping("/trades")
    public List<Views.TradeView> trades(@RequestParam(value = "symbol", defaultValue = "BTC") String symbol) {
        market.ensureDetail(symbol);
        return market.getTrades(symbol);
    }

    @GetMapping("/candles")
    public List<Views.Candle> candles(@RequestParam(value = "symbol", defaultValue = "BTC") String symbol,
                                      @RequestParam(value = "interval", defaultValue = "1m") String interval) {
        market.ensureDetail(symbol);
        return market.getCandles(symbol, interval);
    }

    private String tracker(HttpServletRequest request) {
        // The web app proxies every browser request, so all callers share its IP. The bearer token
        // (when present) gives us a per-user key instead.
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            try {
                MessageDigest digest = MessageDigest.getInstance("SHA-256");
                byte[] hash = digest.digest(header.substring(7).trim().getBytes(StandardCharsets.UTF_8));
                return "token:" + Base64.getUrlEncoder().withoutPadding().encodeToString(hash);
            } catch (Exception ignored) {
                // fall through to IP
            }
        }
        String ip = request.getRemoteAddr();
        return "ip:" + (ip == null ? "unknown" : ip);
    }

    private final class StreamClient implements MarketListener {
        private final SseEmitter emitter;
        private final String tracker;
        private final String focus;
        private final Map<String, Views.CompactTicker> pendingTickers = new ConcurrentHashMap<>();
        private final AtomicBoolean closed = new AtomicBoolean();
        private volatile Views.DepthView pendingDepth;
        private final List<Views.TradeView> pendingTrades = Collections.synchronizedList(new ArrayList<>());
        private final List<ScheduledFuture<?>> tasks = new ArrayList<>();

        private StreamClient(SseEmitter emitter, String tracker, String focus) {
            this.emitter = emitter;
            this.tracker = tracker;
            this.focus = focus;
        }

        private void start() {
            tasks.add(scheduler.scheduleAtFixedRate(this::flushTickers, TICKER_FLUSH_MS, TICKER_FLUSH_MS, TimeUnit.MILLISECONDS));
            tasks.add(scheduler.scheduleAtFixedRate(this::flushDepth, DEPTH_FLUSH_MS, DEPTH_FLUSH_MS, TimeUnit.MILLISECONDS));
            tasks.add(scheduler.scheduleAtFixedRate(this::flushTrades, TRADE_FLUSH_MS, TRADE_FLUSH_MS, TimeUnit.MILLISECONDS));
            tasks.add(scheduler.scheduleAtFixedRate(this::heartbeat, 30_000, 30_000, TimeUnit.MILLISECONDS));
            send("status", market.getStatus());
            if (focus != null) {
                Views.DepthView depth = market.getDepth(focus);
                if (depth != null) {
                    send("depth", depth);
                }
                List<Views.TradeView> trades = new ArrayList<>(market.getTrades(focus));
                if (!trades.isEmpty()) {
                    Collections.reverse(trades);
                    send("trades", trades);
                }
            }
        }

        @Override
        public void onTicker(Views.Ticker ticker) {
            if (closed.get()) {
                return;
            }
            pendingTickers.put(ticker.symbol(), new Views.CompactTicker(
                    ticker.symbol(), ticker.price(), ticker.change24h(), ticker.high24h(), ticker.low24h(),
                    ticker.volume24h(), ticker.bid(), ticker.ask(), ticker.ts(), ticker.source()));
        }

        @Override
        public void onStatus(Object status) {
            send("status", status);
        }

        @Override
        public void onDepth(Views.DepthView depth) {
            if (focus != null && focus.equals(depth.symbol())) {
                pendingDepth = depth;
            }
        }

        @Override
        public void onTrade(Views.TradeView trade) {
            if (focus != null && focus.equals(trade.symbol())) {
                synchronized (pendingTrades) {
                    pendingTrades.add(trade);
                    while (pendingTrades.size() > 100) {
                        pendingTrades.remove(0);
                    }
                }
            }
        }

        private void flushTickers() {
            if (closed.get() || pendingTickers.isEmpty()) {
                return;
            }
            List<Views.CompactTicker> batch = new ArrayList<>(pendingTickers.values());
            for (Views.CompactTicker ticker : batch) {
                pendingTickers.remove(ticker.symbol(), ticker);
            }
            send("tickers", batch);
        }

        private void flushDepth() {
            Views.DepthView depth = pendingDepth;
            if (depth == null) {
                return;
            }
            pendingDepth = null;
            send("depth", depth);
        }

        private void flushTrades() {
            List<Views.TradeView> batch;
            synchronized (pendingTrades) {
                if (pendingTrades.isEmpty()) {
                    return;
                }
                batch = new ArrayList<>(pendingTrades);
                pendingTrades.clear();
            }
            send("trades", batch);
        }

        private void heartbeat() {
            if (focus != null) {
                market.ensureDetail(focus);
            }
            try {
                emitter.send(SseEmitter.event().comment("ping"));
            } catch (Exception e) {
                cleanup();
            }
        }

        private void send(String event, Object payload) {
            if (closed.get()) {
                return;
            }
            try {
                String jsonPayload = payload instanceof String s ? s : json.writeValueAsString(payload);
                synchronized (this) {
                    emitter.send(SseEmitter.event().name(event).data(jsonPayload));
                }
            } catch (Exception e) {
                cleanup();
            }
        }

        private void cleanup() {
            if (!closed.compareAndSet(false, true)) {
                return;
            }
            market.removeListener(this);
            for (ScheduledFuture<?> task : tasks) {
                task.cancel(false);
            }
            int left = openStreams.getOrDefault(tracker, 1) - 1;
            if (left > 0) {
                openStreams.put(tracker, left);
            } else {
                openStreams.remove(tracker);
            }
            totalStreams.decrementAndGet();
            try {
                emitter.complete();
            } catch (Exception ignored) {
            }
        }
    }
}
