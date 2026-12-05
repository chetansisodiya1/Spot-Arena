package com.papermarket.service.impl;

import com.papermarket.common.Errors;
import com.papermarket.common.PriceFeed;
import com.papermarket.dto.CreateDcaRequest;
import com.papermarket.dto.CreateOrderRequest;
import com.papermarket.dto.Views;
import com.papermarket.entity.Asset;
import com.papermarket.entity.DcaPlan;
import com.papermarket.entity.DcaRun;
import com.papermarket.repository.AssetRepository;
import com.papermarket.repository.DcaPlanRepository;
import com.papermarket.repository.DcaRunRepository;
import com.papermarket.repository.StrategyTagRepository;
import com.papermarket.repository.UserRepository;
import com.papermarket.security.Claims;
import com.papermarket.service.DcaService;
import com.papermarket.service.TradingService;
import com.papermarket.util.Time;


import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

@Service
public class DcaServiceImpl implements DcaService {
    private static final Logger log = LoggerFactory.getLogger(DcaServiceImpl.class);

    private final DcaPlanRepository plans;
    private final DcaRunRepository runs;
    private final AssetRepository assets;
    private final UserRepository users;
    private final StrategyTagRepository tags;
    private final PriceFeed market;
    private final TradingService trading;
    private final AtomicBoolean running = new AtomicBoolean(false);

    public DcaServiceImpl(DcaPlanRepository plans, DcaRunRepository runs, AssetRepository assets,
                      UserRepository users, StrategyTagRepository tags, PriceFeed market, TradingService trading) {
        this.plans = plans;
        this.runs = runs;
        this.assets = assets;
        this.users = users;
        this.tags = tags;
        this.market = market;
        this.trading = trading;
    }

    @Transactional
    public Views.DcaPlanView create(UUID userId, CreateDcaRequest input) {
        String symbol = market.normalizeSymbol(input.symbol);
        UUID assetId = assets.findIdBySymbol(symbol)
                .orElseThrow(() -> Errors.validation("Unknown asset " + symbol));
        if (input.fiatAmount == null || input.fiatAmount.signum() <= 0) {
            throw Errors.validation("Amount must be positive");
        }

        DcaPlan plan = new DcaPlan();
        plan.user = users.getReferenceById(userId);
        plan.asset = assets.getReferenceById(assetId);
        plan.fiatAmount = input.fiatAmount.setScale(2, RoundingMode.HALF_UP);
        plan.interval = input.interval;
        plan.nextRunAt = Instant.now();
        plan.status = "ACTIVE";
        plan.strategyTag = input.tagId == null ? null : tags.getReferenceById(UUID.fromString(input.tagId));
        plan.createdAt = Instant.now();
        plans.save(plan);
        return toView(plan, symbol);
    }

    @Transactional(readOnly = true)
    public List<Views.DcaPlanView> list(UUID userId) {
        return plans.findByUser_IdOrderByCreatedAtDesc(userId).stream()
                .map(plan -> toView(plan, plan.asset.symbol, tagId(plan.id)))
                .toList();
    }

    @Transactional
    public Views.DcaPlanView setStatus(UUID userId, UUID id, String status) {
        DcaPlan plan = plans.findByIdAndUser_Id(id, userId)
                .orElseThrow(() -> Errors.notFound("DCA plan not found"));
        plan.status = status;
        plan.cancelledAt = "CANCELLED".equals(status) ? Instant.now() : null;
        plan.nextRunAt = "PAUSED".equals(status)
                ? Instant.now().plusSeconds(24 * 60 * 60)
                : Instant.now();
        plans.save(plan);
        String symbol = plans.findSymbolById(id).orElse("BTC");
        return toView(plan, symbol, tagId(id));
    }

    public Views.DcaPlanView runNow(UUID userId, UUID id) {
        DcaPlan plan = plans.findByIdAndUser_Id(id, userId)
                .orElseThrow(() -> Errors.notFound("DCA plan not found"));
        if (!"ACTIVE".equals(plan.status)) {
            throw Errors.validation("Only active DCA plans can run");
        }
        if (!execute(plan)) {
            throw Errors.validation("DCA plan is already running");
        }
        DcaPlan updated = plans.findById(id).orElse(plan);
        String symbol = plans.findSymbolById(id).orElse("BTC");
        return toView(updated, symbol, tagId(id));
    }

    @Transactional(readOnly = true)
    public List<Views.DcaRunView> runs(UUID userId) {
        return runs.findByUser_IdOrderByExecutedAtDesc(userId, PageRequest.of(0, 50)).stream()
                .map(run -> new Views.DcaRunView(
                        run.id.toString(),
                        run.plan.id.toString(),
                        Time.iso(run.executedAt),
                        run.plan.asset.symbol,
                        run.status,
                        run.quantity == null ? null : run.quantity.doubleValue(),
                        run.price == null ? null : run.price.doubleValue(),
                        run.error))
                .toList();
    }

    @Scheduled(fixedDelay = 30_000, initialDelay = 30_000)
    public void tick() {
        if (!running.compareAndSet(false, true)) {
            return;
        }
        try {
            for (DcaPlan plan : plans.findTop50ByStatusAndNextRunAtLessThanEqualOrderByNextRunAtAsc(
                    "ACTIVE", Instant.now())) {
                execute(plan);
            }
        } catch (RuntimeException e) {
            log.warn("DCA tick failed: {}", e.getMessage());
        } finally {
            running.set(false);
        }
    }

    /** Claims the plan's current slot, then buys. Returns false if another worker claimed it. */
    private boolean execute(DcaPlan plan) {
        UUID userId = plans.findUserIdById(plan.id).orElse(null);
        if (userId == null) {
            return false;
        }
        Instant current = plan.nextRunAt;
        Instant next = nextDate(plan.interval);
        if (plans.claim(plan.id, current, next) == 0) {
            return false;
        }

        try {
            String symbol = plans.findSymbolById(plan.id).orElseThrow(() -> new IllegalStateException("Asset missing"));
            double priceValue = market.getPrice(symbol);
            BigDecimal price = BigDecimal.valueOf(priceValue);
            if (priceValue <= 0 || !Double.isFinite(priceValue)) {
                throw new IllegalStateException("No price for " + symbol);
            }
            BigDecimal quantity = plan.fiatAmount.divide(price, MathContext.DECIMAL128);

            CreateOrderRequest request = new CreateOrderRequest();
            request.symbol = symbol;
            request.side = "buy";
            request.quantity = quantity;
            request.type = "MARKET";
            request.direction = "LONG";
            request.leverage = BigDecimal.ONE;
            request.strategyTagId = plans.findTagIdById(plan.id).map(UUID::toString).orElse(null);
            request.idempotencyKey = "dca-" + plan.id + "-" + current.toEpochMilli();
            Views.FillReceipt receipt = trading.placeOrder(userId, request);

            DcaRun run = new DcaRun();
            run.plan = plans.getReferenceById(plan.id);
            run.user = users.getReferenceById(userId);
            run.executedAt = Instant.now();
            run.price = price;
            run.quantity = quantity;
            run.orderId = UUID.fromString(receipt.orderId());
            run.status = "SUCCESS";
            runs.save(run);
            log.info("DCA plan {} bought {} {}", plan.id, quantity, symbol);
        } catch (RuntimeException e) {
            String message = e.getMessage() == null ? "Execution failed" : e.getMessage();
            DcaRun run = new DcaRun();
            run.plan = plans.getReferenceById(plan.id);
            run.user = users.getReferenceById(userId);
            run.executedAt = Instant.now();
            run.status = "FAILED";
            run.error = message.substring(0, Math.min(300, message.length()));
            runs.save(run);
            log.warn("DCA plan {} failed: {}", plan.id, message);
        }
        return true;
    }

    private UUID tagId(UUID planId) {
        return plans.findTagIdById(planId).orElse(null);
    }

    private Instant nextDate(String interval) {
        ZonedDateTime now = Instant.now().atZone(ZoneOffset.UTC);
        return switch (interval) {
            case "WEEKLY" -> now.plusWeeks(1).toInstant();
            case "MONTHLY" -> now.plusMonths(1).toInstant();
            default -> now.plusDays(1).toInstant();
        };
    }

    private Views.DcaPlanView toView(DcaPlan plan, String symbol) {
        return toView(plan, symbol, null);
    }

    private Views.DcaPlanView toView(DcaPlan plan, String symbol, UUID tagId) {
        return new Views.DcaPlanView(
                plan.id.toString(),
                symbol,
                plan.fiatAmount.doubleValue(),
                plan.interval,
                Time.iso(plan.nextRunAt),
                plan.status,
                tagId == null ? null : tagId.toString());
    }
}
