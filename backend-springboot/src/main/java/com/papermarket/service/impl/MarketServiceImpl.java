package com.papermarket.service.impl;

import com.papermarket.common.Errors;
import com.papermarket.common.MarketListener;
import com.papermarket.configuration.AppProperties;
import com.papermarket.dto.MarketMeta;
import com.papermarket.dto.Views;
import com.papermarket.entity.Asset;
import com.papermarket.entity.Candle;
import com.papermarket.repository.AssetRepository;
import com.papermarket.repository.CandleRepository;
import com.papermarket.service.MarketService;
import com.papermarket.util.Coins;


import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.WebSocket;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

@Service
public class MarketServiceImpl implements MarketService {
    private static final Logger log = LoggerFactory.getLogger(MarketServiceImpl.class);
    private static final long STALE_MS = 10_000;
    private static final long DETAIL_IDLE_MS = 5 * 60_000;
    private static final Set<String> EXCLUDED_BASES = Set.of(
            "USDC", "FDUSD", "TUSD", "USDP", "DAI", "BUSD", "USD1", "EUR", "EURI", "AEUR", "GBP", "TRY",
            "BRL", "XUSD", "USDE", "PYUSD", "RLUSD", "BFUSD", "U", "PAXG", "UST", "USTC", "SUSD");
    private static final Set<String> FEATURED = new HashSet<>(Coins.COINS.stream().map(Coins.Coin::display).toList());

    private final AppProperties properties;
    private final AssetRepository assets;
    private final CandleRepository candles;
    private final JsonMapper json;
    private final HttpClient http;

    private final Map<String, MarketMeta> universe = new ConcurrentHashMap<>();
    private final Map<String, Views.Ticker> tickers = new ConcurrentHashMap<>();
    private final Map<String, String> binanceToSymbol = new ConcurrentHashMap<>();
    private final Map<String, UUID> assetIdBySymbol = new ConcurrentHashMap<>();
    private final Map<String, List<Views.Candle>> candleCache = new ConcurrentHashMap<>();
    private final Map<String, Views.DepthView> depthCache = new ConcurrentHashMap<>();
    private final Map<String, List<Views.TradeView>> tradeCache = new ConcurrentHashMap<>();
    private final Map<String, Long> detailTouched = new ConcurrentHashMap<>();
    private final Set<String> backfilling = ConcurrentHashMap.newKeySet();
    private final List<MarketListener> listeners = new CopyOnWriteArrayList<>();

    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(2, r -> {
        Thread thread = new Thread(r, "market-worker");
        thread.setDaemon(true);
        return thread;
    });

    private volatile WebSocket webSocket;
    private volatile String mode = "binance";
    private volatile long lastTickAt = 0;
    private volatile long connectedAt = 0;
    private volatile int failures = 0;
    private volatile int restFailures = 0;
    private volatile ScheduledFuture<?> restTask;
    private final AtomicBoolean reconnectScheduled = new AtomicBoolean(false);

    public MarketServiceImpl(AppProperties properties, AssetRepository assets, CandleRepository candles, JsonMapper json) {
        this.properties = properties;
        this.assets = assets;
        this.candles = candles;
        this.json = json;
        this.http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    }

    @PostConstruct
    public void init() {
        loadUniverse();
        seedAssets();
        loadSnapshot();
        connectBinance();
        scheduler.scheduleAtFixedRate(this::healthCheck, 3, 3, TimeUnit.SECONDS);
        scheduler.scheduleAtFixedRate(this::sweepDetail, 60, 60, TimeUnit.SECONDS);
        broadcastStatus();
    }

    @PreDestroy
    public void destroy() {
        scheduler.shutdownNow();
        WebSocket ws = webSocket;
        if (ws != null) {
            try {
                ws.abort();
            } catch (Exception ignored) {
            }
        }
    }

    /* ── universe ─────────────────────────────────────────────── */

    private void addMarket(MarketMeta meta) {
        universe.put(meta.symbol(), meta);
        binanceToSymbol.put(meta.binanceSymbol().toLowerCase(), meta.symbol());
    }

    private void loadUniverse() {
        for (Coins.Coin coin : Coins.COINS) {
            addMarket(new MarketMeta(coin.display(), coin.symbol(), coin.name(), null));
        }
        try {
            JsonNode info = getJson(trimSlash(properties.getMarket().getBinanceRest())
                    + "/api/v3/exchangeInfo?permissions=SPOT&symbolStatus=TRADING", Duration.ofSeconds(15));
            JsonNode meta;
            try {
                meta = getJson("https://www.binance.com/bapi/asset/v2/public/asset/asset/get-all-asset",
                        Duration.ofSeconds(15));
            } catch (Exception e) {
                meta = null;
            }
            Map<String, String[]> names = new ConcurrentHashMap<>();
            Set<String> nonCrypto = new HashSet<>();
            if (meta != null && meta.get("data") != null && meta.get("data").isArray()) {
                for (JsonNode row : meta.get("data")) {
                    String code = text(row, "assetCode");
                    if (code == null) {
                        continue;
                    }
                    String assetName = text(row, "assetName");
                    names.put(code, new String[]{assetName == null ? code : assetName, text(row, "fullLogoUrl")});
                    boolean stock = false;
                    JsonNode tags = row.get("tags");
                    if (tags != null && tags.isArray()) {
                        for (JsonNode tag : tags) {
                            if ("bstocks".equalsIgnoreCase(tag.asText())) {
                                stock = true;
                                break;
                            }
                        }
                    }
                    String name = assetName == null ? "" : assetName;
                    if (stock || name.toLowerCase().contains("(bstocks)")
                            || booleanValue(row, "etf") || booleanValue(row, "isLegalMoney")) {
                        nonCrypto.add(code);
                    }
                }
            }
            JsonNode symbols = info.get("symbols");
            if (symbols != null && symbols.isArray()) {
                for (JsonNode row : symbols) {
                    String quote = text(row, "quoteAsset");
                    String status = text(row, "status");
                    String base = text(row, "baseAsset");
                    if (!"USDT".equals(quote) || !"TRADING".equals(status) || base == null) {
                        continue;
                    }
                    JsonNode spot = row.get("isSpotTradingAllowed");
                    if (spot != null && spot.isBoolean() && !spot.asBoolean()) {
                        continue;
                    }
                    if (EXCLUDED_BASES.contains(base) || base.matches(".*(UP|DOWN|BULL|BEAR)$") || nonCrypto.contains(base)) {
                        continue;
                    }
                    String[] known = names.get(base);
                    MarketMeta existing = universe.get(base);
                    String name = existing != null ? existing.name() : (known != null ? known[0] : base);
                    String icon = known != null ? known[1] : null;
                    addMarket(new MarketMeta(base, text(row, "symbol"), name, icon == null || icon.isBlank() ? null : icon));
                }
            }
            log.info("Market universe: {} crypto USDT pairs ({} non-crypto assets excluded)", universe.size(), nonCrypto.size());
        } catch (Exception e) {
            log.warn("Universe load failed, using featured coins only: {}", e.getMessage());
        }
    }

    private void seedAssets() {
        ensureAsset("USDC", "USD Coin (fake)", "USDC", "usd-coin", 2, "stablecoin", null, false);
        for (MarketMeta market : universe.values()) {
            String coinGeckoId = Coins.COINS.stream()
                    .filter(c -> c.display().equals(market.symbol()))
                    .map(Coins.Coin::coinGeckoId)
                    .findFirst().orElse(null);
            ensureAsset(market.symbol(), market.name(), market.binanceSymbol(), coinGeckoId,
                    8, FEATURED.contains(market.symbol()) ? "layer1" : "crypto", market.iconUrl(), true);
        }
        for (Asset asset : assets.findAll()) {
            assetIdBySymbol.put(asset.symbol, asset.id);
            MarketMeta market = universe.get(asset.symbol);
            if (market != null) {
                if (market.name().equals(market.symbol()) && asset.name != null) {
                    universe.put(market.symbol(), new MarketMeta(market.symbol(), market.binanceSymbol(), asset.name, market.iconUrl()));
                }
                if (market.iconUrl() == null && asset.iconUrl != null) {
                    MarketMeta current = universe.get(market.symbol());
                    universe.put(current.symbol(), new MarketMeta(current.symbol(), current.binanceSymbol(), current.name(), asset.iconUrl));
                }
            }
        }
    }

    private void ensureAsset(String symbol, String name, String binanceSymbol, String coinGeckoId,
                             int decimals, String category, String iconUrl, boolean tradeable) {
        Asset asset;
        var existing = assets.findBySymbol(symbol);
        if (existing.isPresent()) {
            asset = existing.get();
            boolean dirty = false;
            if (asset.name == null || asset.name.isBlank()) {
                asset.name = name;
                dirty = true;
            }
            if (asset.iconUrl == null && iconUrl != null) {
                asset.iconUrl = iconUrl;
                dirty = true;
            }
            if (dirty) {
                asset = assets.save(asset);
            }
        } else {
            asset = new Asset();
            asset.symbol = symbol;
            asset.name = name;
            asset.binanceSymbol = binanceSymbol;
            asset.coinGeckoId = coinGeckoId;
            asset.decimals = decimals;
            asset.iconUrl = iconUrl;
            asset.category = category;
            asset.isActive = true;
            asset.isTradeable = tradeable;
            asset = assets.save(asset);
        }
        assetIdBySymbol.put(symbol, asset.id);
    }

    private void loadSnapshot() {
        try {
            JsonNode rows = getJson(trimSlash(properties.getMarket().getBinanceRest()) + "/api/v3/ticker/24hr",
                    Duration.ofSeconds(15));
            int count = 0;
            if (rows.isArray()) {
                for (JsonNode row : rows) {
                    String binanceSymbol = text(row, "symbol");
                    if (binanceSymbol == null) {
                        continue;
                    }
                    String symbol = binanceToSymbol.get(binanceSymbol.toLowerCase());
                    if (symbol == null) {
                        continue;
                    }
                    applyTicker(toTicker(row, symbol, "binance", longValue(row, "closeTime", System.currentTimeMillis())));
                    count++;
                }
            }
            for (String symbol : FEATURED) {
                backfillCandles(symbol);
            }
            log.info("Snapshot loaded for {} symbols", count);
        } catch (Exception e) {
            log.warn("Snapshot failed: {}", e.getMessage());
        }
    }

    private void backfillCandles(String symbol) {
        MarketMeta market = universe.get(symbol);
        if (market == null || !backfilling.add(symbol)) {
            return;
        }
        CompletableFuture.runAsync(() -> {
            try {
                JsonNode rows = getJson(trimSlash(properties.getMarket().getBinanceRest())
                        + "/api/v3/klines?symbol=" + market.binanceSymbol() + "&interval=1m&limit=120",
                        Duration.ofSeconds(10));
                List<Views.Candle> list = new ArrayList<>();
                List<Candle> entities = new ArrayList<>();
                UUID assetId = assetIdBySymbol.get(symbol);
                if (rows.isArray()) {
                    for (JsonNode row : rows) {
                        if (!row.isArray() || row.size() < 6) {
                            continue;
                        }
                        Views.Candle candle = new Views.Candle(
                                row.get(0).asLong() / 1000,
                                row.get(1).asDouble(),
                                row.get(2).asDouble(),
                                row.get(3).asDouble(),
                                row.get(4).asDouble(),
                                row.get(5).asDouble());
                        list.add(candle);
                        if (assetId != null && FEATURED.contains(symbol)) {
                            Candle entity = new Candle();
                            entity.assetId = assetId;
                            entity.interval = "1m";
                            entity.openTime = Instant.ofEpochMilli(row.get(0).asLong());
                            entity.open = BigDecimal.valueOf(candle.open());
                            entity.high = BigDecimal.valueOf(candle.high());
                            entity.low = BigDecimal.valueOf(candle.low());
                            entity.close = BigDecimal.valueOf(candle.close());
                            entity.volume = BigDecimal.valueOf(candle.volume());
                            entity.source = "binance";
                            entities.add(entity);
                        }
                    }
                }
                if (!list.isEmpty()) {
                    candleCache.put(symbol, new CopyOnWriteArrayList<>(list));
                }
                if (!entities.isEmpty()) {
                    try {
                        candles.saveAll(entities);
                    } catch (Exception e) {
                        log.debug("Candle persist skipped for {}: {}", symbol, e.getMessage());
                    }
                }
            } catch (Exception e) {
                log.debug("Candle backfill failed for {}: {}", symbol, e.getMessage());
            } finally {
                backfilling.remove(symbol);
            }
        }, scheduler);
    }

    /* ── Binance streams ──────────────────────────────────────── */

    private List<String> detailStreams(String symbol) {
        MarketMeta market = universe.get(symbol);
        if (market == null) {
            return List.of();
        }
        String pair = market.binanceSymbol().toLowerCase();
        return List.of(pair + "@kline_1m", pair + "@depth20@100ms", pair + "@aggTrade");
    }

    private void sendWs(String method, List<String> params) {
        WebSocket ws = webSocket;
        if (params.isEmpty() || ws == null || ws.isOutputClosed()) {
            return;
        }
        try {
            ws.sendText(json.writeValueAsString(Map.of("method", method, "params", params, "id", System.nanoTime())), true)
                    .exceptionally(e -> null);
        } catch (Exception e) {
            log.debug("WebSocket send failed: {}", e.getMessage());
        }
    }

    public void ensureDetail(String symbol) {
        String normalized = normalizeSymbol(symbol);
        if (!universe.containsKey(normalized)) {
            return;
        }
        if (!candleCache.containsKey(normalized)) {
            backfillCandles(normalized);
        }
        if (FEATURED.contains(normalized)) {
            return;
        }
        boolean isNew = !detailTouched.containsKey(normalized);
        detailTouched.put(normalized, System.currentTimeMillis());
        if (isNew && "binance".equals(mode)) {
            sendWs("SUBSCRIBE", detailStreams(normalized));
        }
    }

    private void sweepDetail() {
        long cutoff = System.currentTimeMillis() - DETAIL_IDLE_MS;
        List<String> idle = detailTouched.entrySet().stream()
                .filter(e -> e.getValue() < cutoff)
                .map(Map.Entry::getKey)
                .toList();
        if (idle.isEmpty()) {
            return;
        }
        for (String symbol : idle) {
            detailTouched.remove(symbol);
            depthCache.remove(symbol);
            tradeCache.remove(symbol);
            candleCache.remove(symbol);
        }
        List<String> params = idle.stream().flatMap(s -> detailStreams(s).stream()).toList();
        sendWs("UNSUBSCRIBE", params);
    }

    private void connectBinance() {
        WebSocket old = webSocket;
        if (old != null) {
            try {
                old.abort();
            } catch (Exception ignored) {
            }
        }
        List<String> streams = new ArrayList<>();
        streams.add("!miniTicker@arr");
        for (String symbol : FEATURED) {
            streams.addAll(detailStreams(symbol));
        }
        String url = trimSlash(properties.getMarket().getBinanceWs()) + "?streams=" + String.join("/", streams);
        mode = "binance";
        connectedAt = System.currentTimeMillis();
        reconnectScheduled.set(false);
        http.newWebSocketBuilder()
                .connectTimeout(Duration.ofSeconds(15))
                .buildAsync(URI.create(url), new BinanceListener())
                .whenComplete((ws, error) -> {
                    if (error != null) {
                        log.warn("Binance WS connect failed: {}", error.getMessage());
                        scheduleReconnect();
                    } else {
                        webSocket = ws;
                        log.info("Binance stream connected ({} markets)", universe.size());
                    }
                });
    }

    private void scheduleReconnect() {
        if (!reconnectScheduled.compareAndSet(false, true)) {
            return;
        }
        scheduler.schedule(() -> {
            reconnectScheduled.set(false);
            if ("binance".equals(mode) || "rest".equals(mode)) {
                connectBinance();
            }
        }, 3, TimeUnit.SECONDS);
    }

    private final class BinanceListener implements WebSocket.Listener {
        private final StringBuilder buffer = new StringBuilder();

        @Override
        public void onOpen(WebSocket webSocket) {
            webSocket.request(1);
            List<String> params = detailTouched.keySet().stream()
                    .flatMap(s -> detailStreams(s).stream()).toList();
            if (!params.isEmpty()) {
                sendWs("SUBSCRIBE", params);
            }
        }

        @Override
        public CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
            buffer.append(data);
            if (last) {
                String message = buffer.toString();
                buffer.setLength(0);
                try {
                    handleBinanceMessage(message);
                } catch (Exception e) {
                    log.debug("Binance message parse failed: {}", e.getMessage());
                }
            }
            webSocket.request(1);
            return null;
        }

        @Override
        public CompletionStage<?> onClose(WebSocket webSocket, int statusCode, String reason) {
            if (webSocket == MarketServiceImpl.this.webSocket) {
                log.warn("Binance WS closed ({}): {}", statusCode, reason);
                scheduleReconnect();
            }
            return null;
        }

        @Override
        public void onError(WebSocket webSocket, Throwable error) {
            if (webSocket == MarketServiceImpl.this.webSocket) {
                log.warn("Binance WS error: {}", error.getMessage());
                scheduleReconnect();
            }
        }
    }

    private void handleBinanceMessage(String raw) throws Exception {
        JsonNode message = json.readTree(raw);
        JsonNode data = message.get("data");
        if (data == null) {
            return;
        }
        if (data.isArray()) {
            handleMiniTickers(data);
        } else if ("kline".equals(text(data, "e"))) {
            handleKline(data.get("k"));
        } else if ("aggTrade".equals(text(data, "e"))) {
            handleAggTrade(data);
        } else if (data.get("bids") != null && data.get("asks") != null) {
            String stream = text(message, "stream");
            String pair = stream == null ? null : stream.split("@")[0];
            String symbol = pair == null ? null : binanceToSymbol.get(pair);
            if (symbol != null) {
                handleDepth(symbol, data);
            }
        }
        lastTickAt = System.currentTimeMillis();
    }

    private void handleMiniTickers(JsonNode rows) {
        for (JsonNode row : rows) {
            String symbol = binanceToSymbol.get(text(row, "s").toLowerCase());
            if (symbol == null) {
                continue;
            }
            MarketMeta meta = universe.get(symbol);
            double price = doubleValue(row, "c", 0);
            double open = doubleValue(row, "o", 0);
            Views.Ticker previous = tickers.get(symbol);
            Views.DepthView depth = depthCache.get(symbol);
            double bid = depth != null && !depth.bids().isEmpty() ? depth.bids().get(0).price() : price;
            double ask = depth != null && !depth.asks().isEmpty() ? depth.asks().get(0).price() : price;
            applyTicker(new Views.Ticker(
                    symbol,
                    meta == null ? symbol : meta.name(),
                    meta == null ? null : meta.iconUrl(),
                    price,
                    open != 0 ? ((price - open) / open) * 100 : (previous == null ? 0 : previous.change24h()),
                    doubleValue(row, "h", 0),
                    doubleValue(row, "l", 0),
                    doubleValue(row, "q", 0),
                    bid,
                    ask,
                    longValue(row, "E", System.currentTimeMillis()),
                    "binance"));
        }
    }

    private void handleKline(JsonNode k) {
        if (k == null) {
            return;
        }
        String symbol = binanceToSymbol.get(text(k, "s").toLowerCase());
        if (symbol == null) {
            return;
        }
        Views.Candle candle = new Views.Candle(
                longValue(k, "t", 0) / 1000,
                doubleValue(k, "o", 0),
                doubleValue(k, "h", 0),
                doubleValue(k, "l", 0),
                doubleValue(k, "c", 0),
                doubleValue(k, "v", 0));
        List<Views.Candle> list = candleCache.computeIfAbsent(symbol, s -> new CopyOnWriteArrayList<>());
        synchronized (list) {
            int last = list.size() - 1;
            if (last >= 0 && list.get(last).time() == candle.time()) {
                list.set(last, candle);
            } else {
                list.add(candle);
            }
            while (list.size() > 200) {
                list.remove(0);
            }
        }
        for (MarketListener listener : listeners) {
            try {
                listener.onCandle(symbol, candle);
            } catch (Exception ignored) {
            }
        }
    }

    private void handleDepth(String symbol, JsonNode data) {
        List<Views.DepthLevel> bids = levels(data.get("bids"), 20);
        List<Views.DepthLevel> asks = levels(data.get("asks"), 20);
        Views.DepthView view = new Views.DepthView(symbol, bids, asks, System.currentTimeMillis());
        depthCache.put(symbol, view);
        Views.Ticker ticker = tickers.get(symbol);
        if (ticker != null && !bids.isEmpty() && !asks.isEmpty()) {
            applyTicker(new Views.Ticker(ticker.symbol(), ticker.name(), ticker.iconUrl(), ticker.price(),
                    ticker.change24h(), ticker.high24h(), ticker.low24h(), ticker.volume24h(),
                    bids.get(0).price(), asks.get(0).price(), ticker.ts(), ticker.source()));
        }
        for (MarketListener listener : listeners) {
            try {
                listener.onDepth(view);
            } catch (Exception ignored) {
            }
        }
    }

    private List<Views.DepthLevel> levels(JsonNode rows, int max) {
        List<Views.DepthLevel> levels = new ArrayList<>();
        if (rows == null || !rows.isArray()) {
            return levels;
        }
        int count = 0;
        for (JsonNode row : rows) {
            if (count++ >= max || !row.isArray() || row.size() < 2) {
                break;
            }
            levels.add(new Views.DepthLevel(row.get(0).asDouble(), row.get(1).asDouble()));
        }
        return levels;
    }

    private void handleAggTrade(JsonNode data) {
        String symbol = binanceToSymbol.get(text(data, "s").toLowerCase());
        if (symbol == null) {
            return;
        }
        long id = longValue(data, "t", longValue(data, "a", System.currentTimeMillis()));
        Views.TradeView trade = new Views.TradeView(
                id,
                symbol,
                doubleValue(data, "p", 0),
                doubleValue(data, "q", 0),
                booleanValue(data, "m"),
                longValue(data, "T", System.currentTimeMillis()));
        List<Views.TradeView> list = tradeCache.computeIfAbsent(symbol, s -> new CopyOnWriteArrayList<>());
        synchronized (list) {
            if (list.stream().noneMatch(existing -> existing.id() == id)) {
                list.add(0, trade);
                while (list.size() > 50) {
                    list.remove(list.size() - 1);
                }
            }
        }
        for (MarketListener listener : listeners) {
            try {
                listener.onTrade(trade);
            } catch (Exception ignored) {
            }
        }
    }

    private void applyTicker(Views.Ticker ticker) {
        tickers.put(ticker.symbol(), ticker);
        lastTickAt = System.currentTimeMillis();
        for (MarketListener listener : listeners) {
            try {
                listener.onTicker(ticker);
            } catch (Exception ignored) {
            }
        }
    }

    /* ── health / fallbacks ───────────────────────────────────── */

    private void healthCheck() {
        if (!"binance".equals(mode)) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now - lastTickAt < STALE_MS) {
            if ("binance".equals(mode) && now - connectedAt > 60_000) {
                failures = 0;
            }
            return;
        }
        failures++;
        if ("binance".equals(mode) && failures < 3) {
            log.warn("Price feed stale ({}/3), reconnecting Binance", failures);
            connectBinance();
            return;
        }
        log.warn("Switching to REST polling fallback");
        startRestPolling();
    }

    private void startRestPolling() {
        mode = "rest";
        restFailures = 0;
        WebSocket ws = webSocket;
        if (ws != null) {
            try {
                ws.abort();
            } catch (Exception ignored) {
            }
        }
        if (restTask != null && !restTask.isCancelled()) {
            return;
        }
        Runnable poll = () -> {
            try {
                JsonNode rows = getJson(trimSlash(properties.getMarket().getBinanceRest()) + "/api/v3/ticker/24hr",
                        Duration.ofSeconds(15));
                if (rows.isArray()) {
                    for (JsonNode row : rows) {
                        String symbol = binanceToSymbol.get(text(row, "symbol").toLowerCase());
                        if (symbol != null) {
                            applyTicker(toTicker(row, symbol, "rest", System.currentTimeMillis()));
                        }
                    }
                }
                restFailures = 0;
            } catch (Exception e) {
                restFailures++;
                if (restFailures >= 3) {
                    log.warn("Binance REST polling failed ({}/3), switching to Coinbase REST fallback", restFailures);
                    startCoinbasePolling();
                }
            }
        };
        poll.run();
        restTask = scheduler.scheduleAtFixedRate(poll, 5, 5, TimeUnit.SECONDS);
        broadcastStatus();
    }

    private void startCoinbasePolling() {
        if ("coinbase".equals(mode)) {
            return;
        }
        mode = "coinbase";
        WebSocket ws = webSocket;
        if (ws != null) {
            try {
                ws.abort();
            } catch (Exception ignored) {
            }
        }
        ScheduledFuture<?> current = restTask;
        if (current != null) {
            current.cancel(false);
            restTask = null;
        }
        Runnable poll = () -> {
            int updated = 0;
            for (String symbol : FEATURED) {
                MarketMeta meta = universe.get(symbol);
                if (meta == null) {
                    continue;
                }
                try {
                    JsonNode row = getJson(
                            trimSlash(properties.getMarket().getCoinbaseRest())
                                    + "/products/" + symbol + "-USD/stats",
                            Duration.ofSeconds(8));
                    double last = doubleValue(row, "last", 0);
                    if (last <= 0) {
                        continue;
                    }
                    double open = doubleValue(row, "open", last);
                    double high = doubleValue(row, "high", last);
                    double low = doubleValue(row, "low", last);
                    double baseVolume = doubleValue(row, "volume", 0);
                    applyTicker(new Views.Ticker(
                            symbol,
                            meta.name(),
                            meta.iconUrl(),
                            last,
                            open > 0 ? ((last - open) / open) * 100 : 0,
                            high > 0 ? high : last,
                            low > 0 ? low : last,
                            baseVolume * last,
                            last,
                            last,
                            System.currentTimeMillis(),
                            "coinbase"));
                    updated++;
                } catch (Exception e) {
                    log.debug("Coinbase ticker fetch failed for {}: {}", symbol, e.getMessage());
                }
            }
            if (updated > 0) {
                broadcastStatus();
            }
        };
        poll.run();
        restTask = scheduler.scheduleAtFixedRate(poll, 5, 5, TimeUnit.SECONDS);
        broadcastStatus();
        log.warn("Coinbase REST fallback active for featured markets");
    }

    private Views.Ticker toTicker(JsonNode row, String symbol, String source, long ts) {
        MarketMeta meta = universe.get(symbol);
        return new Views.Ticker(
                symbol,
                meta == null ? symbol : meta.name(),
                meta == null ? null : meta.iconUrl(),
                doubleValue(row, "lastPrice", 0),
                doubleValue(row, "priceChangePercent", 0),
                doubleValue(row, "highPrice", 0),
                doubleValue(row, "lowPrice", 0),
                doubleValue(row, "quoteVolume", 0),
                doubleValue(row, "bidPrice", 0),
                doubleValue(row, "askPrice", 0),
                ts,
                source);
    }

    private void broadcastStatus() {
        Map<String, Object> status = getStatus();
        for (MarketListener listener : listeners) {
            try {
                listener.onStatus(status);
            } catch (Exception ignored) {
            }
        }
    }

    /* ── public API ───────────────────────────────────────────── */

    public void addListener(MarketListener listener) {
        listeners.add(listener);
    }

    public void removeListener(MarketListener listener) {
        listeners.remove(listener);
    }

    @Override
    public String normalizeSymbol(String symbol) {
        if (symbol == null) {
            return "";
        }
        String match = binanceToSymbol.get(symbol.toLowerCase());
        return match != null ? match : symbol.toUpperCase();
    }

    @Override
    public Views.Ticker getTicker(String symbol) {
        return tickers.get(normalizeSymbol(symbol));
    }

    public List<Views.Ticker> getAllTickers() {
        return tickers.values().stream()
                .sorted(Comparator.comparingDouble(Views.Ticker::volume24h).reversed())
                .toList();
    }

    @Override
    public double getPrice(String symbol) {
        Views.Ticker ticker = getTicker(symbol);
        if (ticker == null || !Double.isFinite(ticker.price()) || ticker.price() <= 0) {
            throw Errors.unavailable("No live price for " + symbol);
        }
        return ticker.price();
    }

    public Views.DepthView getDepth(String symbol) {
        return depthCache.get(normalizeSymbol(symbol));
    }

    public List<Views.TradeView> getTrades(String symbol) {
        return tradeCache.getOrDefault(normalizeSymbol(symbol), List.of());
    }

    public List<Views.Candle> getCandles(String symbol, String interval) {
        String normalized = normalizeSymbol(symbol);
        if (!candleCache.containsKey(normalized) && universe.containsKey(normalized)) {
            backfillCandles(normalized);
        }
        return candleCache.getOrDefault(normalized, List.of());
    }

    @Override
    public Map<String, Object> getStatus() {
        Map<String, Object> status = new java.util.LinkedHashMap<>();
        status.put("source", mode);
        status.put("stale", System.currentTimeMillis() - lastTickAt > STALE_MS);
        status.put("lastTickAt", lastTickAt == 0 ? null : lastTickAt);
        return status;
    }

    /* ── helpers ──────────────────────────────────────────────── */

    private JsonNode getJson(String url, Duration timeout) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create(url)).timeout(timeout).GET().build();
        HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IllegalStateException("HTTP " + response.statusCode());
        }
        return json.readTree(response.body());
    }

    private static String text(JsonNode node, String field) {
        JsonNode value = node == null ? null : node.get(field);
        return value == null || value.isNull() ? null : value.asText();
    }

    private static double doubleValue(JsonNode node, String field, double fallback) {
        JsonNode value = node == null ? null : node.get(field);
        return value == null || value.isNull() ? fallback : value.asDouble();
    }

    private static long longValue(JsonNode node, String field, long fallback) {
        JsonNode value = node == null ? null : node.get(field);
        return value == null || value.isNull() ? fallback : value.asLong();
    }

    private static boolean booleanValue(JsonNode node, String field) {
        JsonNode value = node == null ? null : node.get(field);
        return value != null && value.isBoolean() && value.asBoolean();
    }

    private static String trimSlash(String value) {
        return value == null ? "" : value.replaceAll("/+$", "");
    }
}
