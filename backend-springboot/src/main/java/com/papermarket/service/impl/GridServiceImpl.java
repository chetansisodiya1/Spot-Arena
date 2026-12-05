package com.papermarket.service.impl;

import com.papermarket.common.Errors;
import com.papermarket.common.PriceFeed;
import com.papermarket.dto.CreateGridRequest;
import com.papermarket.dto.CreateOrderRequest;
import com.papermarket.dto.Views;
import com.papermarket.entity.GridBot;
import com.papermarket.entity.GridOrder;
import com.papermarket.entity.Order;
import com.papermarket.repository.AssetRepository;
import com.papermarket.repository.FillRepository;
import com.papermarket.repository.GridBotRepository;
import com.papermarket.repository.GridOrderRepository;
import com.papermarket.repository.OrderRepository;
import com.papermarket.repository.UserRepository;
import com.papermarket.service.GridService;
import com.papermarket.service.TradingService;
import com.papermarket.util.GridMath;


import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.MathContext;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

@Service
public class GridServiceImpl implements GridService {
    private static final Logger log = LoggerFactory.getLogger(GridServiceImpl.class);

    private final GridBotRepository bots;
    private final GridOrderRepository gridOrders;
    private final OrderRepository orders;
    private final FillRepository fills;
    private final AssetRepository assets;
    private final UserRepository users;
    private final PriceFeed market;
    private final TradingService trading;
    private final AtomicBoolean running = new AtomicBoolean(false);

    public GridServiceImpl(GridBotRepository bots, GridOrderRepository gridOrders, OrderRepository orders,
                       FillRepository fills, AssetRepository assets, UserRepository users,
                       PriceFeed market, TradingService trading) {
        this.bots = bots;
        this.gridOrders = gridOrders;
        this.orders = orders;
        this.fills = fills;
        this.assets = assets;
        this.users = users;
        this.market = market;
        this.trading = trading;
    }

    @Transactional
    public Views.GridBotView create(UUID userId, CreateGridRequest input) {
        String symbol = market.normalizeSymbol(input.symbol);
        if (input.lower.compareTo(input.upper) >= 0) {
            throw Errors.validation("Upper price must exceed lower price");
        }
        if (input.gridCount < 2 || input.gridCount > 20) {
            throw Errors.validation("Grid count must be 2-20");
        }
        if (input.amountPerGrid.signum() <= 0) {
            throw Errors.validation("Amount per grid must be positive");
        }
        UUID assetId = assets.findIdBySymbol(symbol)
                .orElseThrow(() -> Errors.validation("Unknown asset " + symbol));

        GridBot bot = new GridBot();
        bot.user = users.getReferenceById(userId);
        bot.asset = assets.getReferenceById(assetId);
        bot.lowerPrice = input.lower;
        bot.upperPrice = input.upper;
        bot.gridCount = input.gridCount;
        bot.amountPerGrid = input.amountPerGrid;
        bot.status = "ACTIVE";
        bot.realizedPnl = BigDecimal.ZERO;
        bot.createdAt = Instant.now();
        bots.save(bot);

        double mark = market.getPrice(symbol);
        List<BigDecimal> levels = GridMath.levels(input.lower, input.upper, input.gridCount);
        for (int index = 0; index < levels.size(); index += 1) {
            BigDecimal price = levels.get(index);
            if (price.compareTo(BigDecimal.valueOf(mark)) >= 0 || price.signum() <= 0) {
                continue;
            }
            BigDecimal quantity = input.amountPerGrid.divide(price, MathContext.DECIMAL128);
            placeGridOrder(bot.id, userId, symbol, index, "buy", price, quantity,
                    "grid-" + bot.id + "-" + index + "-init");
        }
        return toView(bot, symbol);
    }

    @Transactional(readOnly = true)
    public List<Views.GridBotView> list(UUID userId) {
        return bots.findByUser_IdOrderByCreatedAtDesc(userId).stream()
                .map(bot -> toView(bot, bot.asset.symbol))
                .toList();
    }

    @Transactional
    public void stop(UUID userId, UUID id) {
        GridBot bot = bots.findByIdAndUser_Id(id, userId)
                .orElseThrow(() -> Errors.notFound("Grid bot not found"));
        if (!"ACTIVE".equals(bot.status)) {
            throw Errors.notFound("Grid bot not found");
        }
        // Stop first so the tick stops placing counter orders for this bot.
        bot.status = "STOPPED";
        bot.stoppedAt = Instant.now();
        bots.save(bot);

        for (GridOrder gridOrder : gridOrders.findByBot_IdAndStatus(id, "OPEN")) {
            Order order = orders.findById(gridOrder.orderId).orElse(null);
            String orderStatus = order == null ? "CANCELLED" : order.status;
            String finalStatus = orderStatus;
            if ("OPEN".equals(orderStatus)) {
                try {
                    trading.cancelOrder(userId, gridOrder.orderId);
                } catch (RuntimeException e) {
                    // The engine may have filled it between the read and the cancel.
                    log.debug("Grid order {} not cancelled: {}", gridOrder.orderId, e.getMessage());
                }
                finalStatus = orders.findById(gridOrder.orderId).map(o -> o.status).orElse("CANCELLED");
            }
            gridOrder.status = finalStatus;
            gridOrders.save(gridOrder);
        }
        refreshPnl(id);
    }

    @Scheduled(fixedDelay = 5_000, initialDelay = 5_000)
    public void tick() {
        if (!running.compareAndSet(false, true)) {
            return;
        }
        try {
            processBatch();
        } catch (RuntimeException e) {
            log.warn("Grid tick failed: {}", e.getMessage());
        } finally {
            running.set(false);
        }
    }

    @Transactional
    public void processBatch() {
        for (GridBot bot : bots.findByStatus("ACTIVE")) {
            boolean filledAny = false;
            List<BigDecimal> levels = GridMath.levels(bot.lowerPrice, bot.upperPrice, bot.gridCount);
            for (GridOrder gridOrder : gridOrders.findByBot_IdAndStatus(bot.id, "OPEN")) {
                Order order = orders.findById(gridOrder.orderId).orElse(null);
                if (order == null || "OPEN".equals(order.status)
                        || "PENDING".equals(order.status) || "TRIGGERED".equals(order.status)) {
                    continue;
                }
                gridOrder.status = order.status;
                gridOrders.save(gridOrder);
                if (!"FILLED".equals(order.status)) {
                    continue;
                }
                filledAny = true;

                GridMath.CounterOrder next = GridMath.counterOrder(gridOrder.side, gridOrder.level, levels);
                if (next == null) {
                    continue;
                }
                // Sell back exactly what was bought; re-buy with the configured notional.
                BigDecimal quantity = "sell".equals(next.side())
                        ? order.quantity
                        : bot.amountPerGrid.divide(next.price(), MathContext.DECIMAL128);
                placeGridOrder(bot.id, bot.user.id, bot.asset.symbol, next.level(), next.side(), next.price(),
                        quantity, "grid-" + gridOrder.id + "-next");
            }
            if (filledAny) {
                refreshPnl(bot.id);
            }
        }
    }

    private void refreshPnl(UUID botId) {
        BigDecimal pnl = fills.sumRealizedPnlByBot(botId);
        bots.findById(botId).ifPresent(bot -> {
            bot.realizedPnl = pnl == null ? BigDecimal.ZERO : pnl;
            bots.save(bot);
        });
    }

    private void placeGridOrder(UUID botId, UUID userId, String symbol, int level, String side,
                                BigDecimal price, BigDecimal quantity, String idempotencyKey) {
        if (price.signum() <= 0 || quantity.signum() <= 0) {
            return;
        }
        try {
            CreateOrderRequest request = new CreateOrderRequest();
            request.symbol = symbol;
            request.side = side;
            request.quantity = quantity;
            request.type = "LIMIT";
            request.limitPrice = price;
            request.direction = "LONG";
            request.leverage = BigDecimal.ONE;
            request.idempotencyKey = idempotencyKey;
            Views.FillReceipt receipt = trading.placeOrder(userId, request);

            GridOrder gridOrder = new GridOrder();
            gridOrder.bot = bots.getReferenceById(botId);
            gridOrder.orderId = UUID.fromString(receipt.orderId());
            gridOrder.level = level;
            gridOrder.side = side;
            gridOrder.price = price;
            gridOrder.status = "OPEN";
            gridOrder.createdAt = Instant.now();
            gridOrders.save(gridOrder);
        } catch (RuntimeException e) {
            log.warn("Grid order failed: {}", e.getMessage());
        }
    }

    private Views.GridBotView toView(GridBot bot, String symbol) {
        return new Views.GridBotView(
                bot.id.toString(),
                symbol,
                bot.lowerPrice.doubleValue(),
                bot.upperPrice.doubleValue(),
                bot.gridCount,
                bot.amountPerGrid.doubleValue(),
                bot.status,
                bot.realizedPnl.doubleValue());
    }
}
