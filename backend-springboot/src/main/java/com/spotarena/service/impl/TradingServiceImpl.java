package com.spotarena.service.impl;

import com.spotarena.common.Errors;
import com.spotarena.dto.CreateOrderRequest;
import com.spotarena.dto.Views;
import com.spotarena.entity.Asset;
import com.spotarena.entity.Fill;
import com.spotarena.entity.Liquidation;
import com.spotarena.entity.Order;
import com.spotarena.entity.Position;
import com.spotarena.entity.StrategyTag;
import com.spotarena.entity.Wallet;
import com.spotarena.repository.AssetRepository;
import com.spotarena.repository.DailyStatRepository;
import com.spotarena.repository.DcaPlanRepository;
import com.spotarena.repository.DcaRunRepository;
import com.spotarena.repository.EquitySnapshotRepository;
import com.spotarena.repository.FillRepository;
import com.spotarena.repository.LeaderboardEntryRepository;
import com.spotarena.repository.LedgerEntryRepository;
import com.spotarena.repository.LiquidationRepository;
import com.spotarena.repository.OrderRepository;
import com.spotarena.repository.PositionRepository;
import com.spotarena.repository.StrategyTagRepository;
import com.spotarena.repository.UserRepository;
import com.spotarena.repository.WalletRepository;
import com.spotarena.service.MarketService;
import com.spotarena.service.TradingService;
import com.spotarena.service.WalletService;
import com.spotarena.util.Maths;
import com.spotarena.util.OrderStatuses;
import com.spotarena.util.Time;
import com.spotarena.util.TradingMath;
import com.spotarena.util.TriggerEvaluator;


import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

@Service
public class TradingServiceImpl implements TradingService {
    private static final Logger log = LoggerFactory.getLogger(TradingServiceImpl.class);
    private static final BigDecimal DUST = new BigDecimal("0.000000000000000001");
    private static final Set<String> SLIPPAGE_TYPES =
            Set.of("MARKET", "STOP", "TAKE_PROFIT", "STOP_LOSS", "TRAILING_STOP");
    private static final Set<String> AUTO_CANCEL_REASONS = Set.of("LIQUIDATION", "STOP_LOSS", "TAKE_PROFIT");
    private static final String ENGINE_LOCK = "spotarena:engine";

    private final MarketService market;
    private final WalletService walletsService;
    private final OrderRepository orders;
    private final PositionRepository positions;
    private final FillRepository fills;
    private final LiquidationRepository liquidations;
    private final WalletRepository wallets;
    private final LedgerEntryRepository ledgerEntries;
    private final StrategyTagRepository strategyTags;
    private final EquitySnapshotRepository equitySnapshots;
    private final DailyStatRepository dailyStats;
    private final LeaderboardEntryRepository leaderboard;
    private final DcaPlanRepository dcaPlans;
    private final DcaRunRepository dcaRuns;
    private final AssetRepository assets;
    private final UserRepository users;
    private final DataSource dataSource;
    private final TransactionTemplate transactions;
    private final AtomicBoolean engineRunning = new AtomicBoolean(false);

    public TradingServiceImpl(MarketService market, WalletService walletsService,
                              OrderRepository orders, PositionRepository positions,
                              FillRepository fills, LiquidationRepository liquidations,
                              WalletRepository wallets, LedgerEntryRepository ledgerEntries,
                              StrategyTagRepository strategyTags,
                              EquitySnapshotRepository equitySnapshots,
                              DailyStatRepository dailyStats,
                              LeaderboardEntryRepository leaderboard,
                              DcaPlanRepository dcaPlans, DcaRunRepository dcaRuns,
                              AssetRepository assets, UserRepository users,
                              DataSource dataSource, TransactionTemplate transactions) {
        this.market = market;
        this.walletsService = walletsService;
        this.orders = orders;
        this.positions = positions;
        this.fills = fills;
        this.liquidations = liquidations;
        this.wallets = wallets;
        this.ledgerEntries = ledgerEntries;
        this.strategyTags = strategyTags;
        this.equitySnapshots = equitySnapshots;
        this.dailyStats = dailyStats;
        this.leaderboard = leaderboard;
        this.dcaPlans = dcaPlans;
        this.dcaRuns = dcaRuns;
        this.assets = assets;
        this.users = users;
        this.dataSource = dataSource;
        this.transactions = transactions;
    }

    // ---------- public API ----------

    @Override
    @Transactional
    public Views.FillReceipt placeOrder(UUID userId, CreateOrderRequest dto) {
        String symbol = market.normalizeSymbol(dto.symbol);
        BigDecimal quantity = dto.quantity;
        if (quantity == null || quantity.signum() <= 0) {
            throw Errors.validation("Quantity must be positive");
        }

        Order duplicate = orders.findByUser_IdAndIdempotencyKey(userId, dto.idempotencyKey).orElse(null);
        if (duplicate != null) {
            return receiptForOrder(duplicate.id);
        }

        String type = dto.type == null ? "MARKET" : dto.type;
        String direction = dto.direction == null ? "LONG" : dto.direction;
        boolean useLeverage = "SHORT".equals(direction)
                || (dto.leverage != null && dto.leverage.compareTo(BigDecimal.ONE) > 0);
        BigDecimal leverage = useLeverage && dto.leverage != null ? dto.leverage : BigDecimal.ONE;
        if (leverage.compareTo(BigDecimal.ONE) < 0 || leverage.compareTo(BigDecimal.valueOf(25)) > 0) {
            throw Errors.validation("Leverage must be 1-25");
        }

        String marketType = dto.marketType != null
                ? dto.marketType
                : (leverage.compareTo(BigDecimal.ONE) > 0 || "SHORT".equals(direction) ? "MARGIN" : "SPOT");
        BigDecimal price = BigDecimal.valueOf(market.getPrice(symbol));
        walletsService.ensureWallets(userId);
        UUID assetId = assetId(symbol);

        boolean closing = ("LONG".equals(direction) && "sell".equalsIgnoreCase(dto.side))
                || ("SHORT".equals(direction) && "buy".equalsIgnoreCase(dto.side));
        if (closing) {
            quantity = clampCloseQuantity(userId, assetId, symbol, marketType, direction, quantity);
        }

        if ("MARKET".equals(type)) {
            return fill(new FillParams(userId, symbol, dto.side, quantity, price, direction, leverage, type,
                    null, dto.idempotencyKey, dto.takeProfitPrice, dto.stopLossPrice,
                    parseTag(dto.strategyTagId), marketType, null, null, false, null));
        }

        if ("OCO".equals(type)) {
            if (dto.takeProfitPrice == null || dto.stopLossPrice == null) {
                throw Errors.validation("OCO orders require takeProfitPrice and stopLossPrice");
            }
            Order primary = newOrder(userId, assetId, dto.side, direction, quantity, leverage, marketType,
                    "TAKE_PROFIT", dto.idempotencyKey, parseTag(dto.strategyTagId));
            primary.stopPrice = dto.takeProfitPrice;
            orders.save(primary);

            Order secondary = newOrder(userId, assetId, dto.side, direction, quantity, leverage, marketType,
                    "STOP_LOSS", dto.idempotencyKey + ":oco", parseTag(dto.strategyTagId));
            secondary.stopPrice = dto.stopLossPrice;
            secondary.parentOrderId = primary.id;
            orders.save(secondary);

            BigDecimal notionalValue = TradingMath.notional(quantity, price);
            return new Views.FillReceipt(primary.id.toString(), "OPEN", "OCO", price.doubleValue(),
                    notionalValue.doubleValue(), TradingMath.feeFor(notionalValue).doubleValue(),
                    0d, null, 0d);
        }

        BigDecimal trailPercent = "TRAILING_STOP".equals(type)
                ? (dto.trailPercent == null ? BigDecimal.valueOf(2) : dto.trailPercent)
                : BigDecimal.ZERO;
        BigDecimal trailPrice = "TRAILING_STOP".equals(type)
                ? ("buy".equals(dto.side)
                    ? price.multiply(BigDecimal.ONE.add(Maths.div(trailPercent, 100)))
                    : price.multiply(BigDecimal.ONE.subtract(Maths.div(trailPercent, 100))))
                : null;

        Order order = newOrder(userId, assetId, dto.side, direction, quantity, leverage, marketType,
                type, dto.idempotencyKey, parseTag(dto.strategyTagId));
        order.limitPrice = dto.limitPrice;
        order.stopPrice = dto.stopPrice;
        order.trailPercent = "TRAILING_STOP".equals(type) ? trailPercent : null;
        order.trailPrice = trailPrice;
        order.takeProfitPrice = dto.takeProfitPrice;
        order.stopLossPrice = dto.stopLossPrice;
        orders.save(order);

        BigDecimal notionalValue = TradingMath.notional(quantity, price);
        return new Views.FillReceipt(order.id.toString(), "OPEN", type, price.doubleValue(),
                notionalValue.doubleValue(), TradingMath.feeFor(notionalValue).doubleValue(),
                0d, null, 0d);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Views.OpenOrderView> getOpenOrders(UUID userId) {
        List<Order> rows = orders.findByUser_IdAndStatusOrderByCreatedAtDesc(userId, "OPEN",
                PageRequest.of(0, 50));
        List<Views.OpenOrderView> result = new ArrayList<>(rows.size());
        for (Order order : rows) {
            result.add(new Views.OpenOrderView(
                    order.id.toString(),
                    order.asset.symbol,
                    order.side.toLowerCase(),
                    order.type,
                    order.quantity.doubleValue(),
                    Time.dn(order.limitPrice),
                    Time.dn(order.stopPrice),
                    Time.dn(order.takeProfitPrice),
                    Time.dn(order.stopLossPrice),
                    Time.dn(order.trailPercent),
                    order.status,
                    Time.iso(order.createdAt)));
        }
        return result;
    }

    @Override
    @Transactional
    public Map<String, Object> cancelOrder(UUID userId, UUID orderId) {
        Order current = orders.findByIdAndUser_Id(orderId, userId)
                .orElseThrow(() -> Errors.notFound("Order not found"));
        OrderStatuses.assertTransition(current.status, "CANCELLED");
        if (!"OPEN".equals(current.status)) {
            throw Errors.notFound("Open order not found");
        }

        current.status = "CANCELLED";
        current.updatedAt = Instant.now();
        orders.save(current);

        List<Order> siblings = orders.findByParentOrderIdAndStatus(orderId, "OPEN");
        for (Order sibling : siblings) {
            sibling.status = "CANCELLED";
            sibling.updatedAt = Instant.now();
        }
        orders.saveAll(siblings);
        return Map.of("ok", true);
    }

    @Override
    @Transactional
    public Views.PortfolioView getPortfolio(UUID userId) {
        walletsService.ensureWallets(userId);
        Wallet cashWallet = walletsService.getWallet(userId, "USDC");
        BigDecimal cash = cashWallet.balance;
        List<Position> open = positions.findByUser_IdAndStatus(userId, "OPEN");
        Map<UUID, Asset> byId = new HashMap<>();
        for (Asset asset : assets.findAll()) {
            byId.put(asset.id, asset);
        }

        BigDecimal spotValue = BigDecimal.ZERO;
        BigDecimal leveragedPnl = BigDecimal.ZERO;
        BigDecimal totalUnrealized = BigDecimal.ZERO;
        List<Views.PositionView> holdings = new ArrayList<>(open.size());

        for (Position position : open) {
            Asset asset = byId.get(position.asset.id);
            if (asset == null) {
                continue;
            }
            double mark = safePrice(asset.symbol, position.averageEntryPrice);
            BigDecimal markValue = BigDecimal.valueOf(mark);
            BigDecimal quantity = position.quantity;
            BigDecimal value = quantity.multiply(markValue);
            BigDecimal pnl = TradingMath.unrealizedPnl(position.averageEntryPrice, markValue, quantity,
                    position.direction);
            totalUnrealized = totalUnrealized.add(pnl);
            if ("MARGIN".equals(position.marketType) || "PERP".equals(position.marketType)) {
                leveragedPnl = leveragedPnl.add(pnl);
            } else {
                spotValue = spotValue.add(value);
            }
            holdings.add(positionView(position, mark, asset.symbol));
        }

        BigDecimal realized = fills.sumRealizedPnl(userId);
        if (realized == null) {
            realized = BigDecimal.ZERO;
        }
        return new Views.PortfolioView(cash.doubleValue(), holdings,
                cash.add(spotValue).add(leveragedPnl).doubleValue(),
                totalUnrealized.doubleValue(), realized.doubleValue());
    }

    @Override
    @Transactional(readOnly = true)
    public List<Views.FillView> getHistory(UUID userId, int limit, int offset) {
        int fetch = offset + limit + 1;
        List<Fill> rows = fills.findByUser_IdOrderByCreatedAtDesc(userId, PageRequest.of(0, Math.max(1, fetch)));
        if (rows.size() > offset) {
            rows = rows.subList(offset, rows.size());
        } else {
            rows = List.of();
        }
        List<Views.FillView> result = new ArrayList<>(rows.size());
        for (Fill fill : rows) {
            result.add(new Views.FillView(
                    fill.id.toString(),
                    fill.asset.symbol,
                    fill.side.toLowerCase(),
                    fill.quantity.doubleValue(),
                    fill.price.doubleValue(),
                    fill.notional.doubleValue(),
                    fill.fee.doubleValue(),
                    fill.realizedPnl == null ? 0d : fill.realizedPnl.doubleValue(),
                    Time.iso(fill.createdAt)));
        }
        return result;
    }

    @Override
    @Transactional
    public void reset(UUID userId) {
        dcaRuns.deleteByUser_Id(userId);
        dcaPlans.deleteByUser_Id(userId);
        fills.deleteByUser_Id(userId);
        liquidations.deleteByUser_Id(userId);
        orders.deleteByUser_Id(userId);
        positions.deleteByUser_Id(userId);
        ledgerEntries.deleteByUser_Id(userId);
        strategyTags.deleteByUser_Id(userId);
        wallets.deleteByUser_Id(userId);
        equitySnapshots.deleteByUser_Id(userId);
        dailyStats.deleteByUserId(userId);
        leaderboard.deleteByUser_Id(userId);
        walletsService.ensureWallets(userId);
    }

    // ---------- convert ----------

    private BigDecimal priceUsd(String symbol) {
        if ("USDC".equals(symbol)) {
            return BigDecimal.ONE;
        }
        return BigDecimal.valueOf(market.getPrice(symbol));
    }

    @Override
    public Views.ConvertQuote quoteConvert(String fromRaw, String toRaw, BigDecimal amount) {
        ConvertMath quote = quoteConvertMath(fromRaw, toRaw, amount);
        return new Views.ConvertQuote(quote.from(), quote.to(), quote.amount().doubleValue(),
                quote.rate().doubleValue(), quote.valueUsd().doubleValue(), quote.fee().doubleValue(),
                quote.receive().doubleValue(), System.currentTimeMillis());
    }

    private ConvertMath quoteConvertMath(String fromRaw, String toRaw, BigDecimal amount) {
        String from = "USDC".equals(fromRaw) ? "USDC" : market.normalizeSymbol(fromRaw);
        String to = "USDC".equals(toRaw) ? "USDC" : market.normalizeSymbol(toRaw);
        if (from.equals(to)) {
            throw Errors.validation("Choose two different assets");
        }
        if (amount == null || amount.signum() <= 0) {
            throw Errors.validation("Amount must be greater than zero");
        }
        BigDecimal fromPrice = priceUsd(from);
        BigDecimal toPrice = priceUsd(to);
        BigDecimal valueUsd = amount.multiply(fromPrice);
        BigDecimal fee = TradingMath.convertFee(valueUsd);
        if (valueUsd.compareTo(fee) <= 0) {
            throw Errors.validation("Amount is too small to cover the conversion fee");
        }
        BigDecimal rate = Maths.div(fromPrice, toPrice);
        BigDecimal receive = Maths.div(valueUsd.subtract(fee), toPrice);
        return new ConvertMath(from, to, amount, fromPrice, toPrice, valueUsd, rate, fee, receive);
    }

    private BigDecimal spotSellCapacity(UUID userId, String symbol) {
        BigDecimal walletBalance = walletsService.getWallet(userId, symbol).balance;
        if ("USDC".equals(symbol)) {
            return walletBalance;
        }
        return Maths.min(walletBalance,
                openPositionQuantity(userId, assetId(symbol), "SPOT", "LONG"));
    }

    @Override
    @Transactional
    public Views.ConvertReceipt convert(UUID userId, String fromRaw, String toRaw, BigDecimal amountRaw) {
        ConvertMath quote = quoteConvertMath(fromRaw, toRaw, amountRaw);
        BigDecimal available = spotSellCapacity(userId, quote.from());
        if (available.signum() <= 0) {
            throw Errors.validation("Insufficient " + quote.from() + " balance");
        }
        if (quote.amount().compareTo(available) > 0) {
            if (!TradingMath.withinBalance(quote.amount(), available)) {
                throw Errors.validation("Insufficient " + quote.from() + " balance");
            }
            // Client sent a double-rounded "Max" amount; convert the exact balance instead.
            quote = quoteConvertMath(fromRaw, toRaw, available);
        }

        String from = quote.from();
        String to = quote.to();
        BigDecimal amount = quote.amount();
        BigDecimal fee = quote.fee();
        long quotedAt = System.currentTimeMillis();

        String key = "convert-" + userId + "-" + System.currentTimeMillis();
        List<PreparedFill> legs = new ArrayList<>(2);
        if (!"USDC".equals(from)) {
            legs.add(prepareFill(new FillParams(userId, from, "sell", amount, quote.fromPrice(), "LONG",
                    BigDecimal.ONE, "MARKET", null, key + "-sell", null, null, null, "SPOT",
                    null, null, true, "USDC".equals(to) ? fee : BigDecimal.ZERO)));
        }
        if (!"USDC".equals(to)) {
            legs.add(prepareFill(new FillParams(userId, to, "buy", quote.receive(),
                    quote.toPrice(), "LONG", BigDecimal.ONE, "MARKET", null, key + "-buy", null, null,
                    null, "SPOT", null, null, true, fee)));
        }

        transactions.executeWithoutResult(status -> {
            for (PreparedFill leg : legs) {
                applyFill(leg);
            }
        });

        Wallet newFrom = walletsService.getWallet(userId, from);
        Wallet newTo = walletsService.getWallet(userId, to);
        return new Views.ConvertReceipt(from, to, quote.amount().doubleValue(), quote.rate().doubleValue(),
                quote.valueUsd().doubleValue(), quote.fee().doubleValue(), quote.receive().doubleValue(),
                quotedAt, newFrom.balance.doubleValue(), newTo.balance.doubleValue());
    }

    private record ConvertMath(String from, String to, BigDecimal amount, BigDecimal fromPrice,
                               BigDecimal toPrice, BigDecimal valueUsd, BigDecimal rate, BigDecimal fee,
                               BigDecimal receive) {
    }

    // ---------- core fill ----------

    private record FillParams(UUID userId, String symbol, String side, BigDecimal quantity, BigDecimal price,
                              String direction, BigDecimal leverage, String type, UUID orderId,
                              String idempotencyKey, BigDecimal takeProfitPrice, BigDecimal stopLossPrice,
                              UUID strategyTagId, String marketType, String closeReason,
                              ClosePosition closePosition, boolean exactPrice, BigDecimal feeOverride) {
    }

    private record ClosePosition(UUID id, BigDecimal quantity) {
    }

    private record PreparedFill(FillParams params, List<TradingMath.SimulatedFill> simulations,
                                BigDecimal execPrice, BigDecimal notionalValue, BigDecimal fee,
                                BigDecimal collateral, String marketType, boolean opening, UUID assetId,
                                UUID cashAssetId) {
    }

    private Views.FillReceipt fill(FillParams params) {
        PreparedFill prepared = prepareFill(params);
        return transactions.execute(status -> applyFill(prepared));
    }

    /** Prices, fees and wallet setup for a fill; no balances change here. */
    private PreparedFill prepareFill(FillParams params) {
        BigDecimal rawNotional = TradingMath.notional(params.quantity(), params.price());
        boolean applySlippage = !params.exactPrice() && SLIPPAGE_TYPES.contains(params.type());
        List<TradingMath.SimulatedFill> simulations = applySlippage
                ? TradingMath.simulateFills(params.price(), params.side(), params.quantity(), rawNotional)
                : List.of(new TradingMath.SimulatedFill(params.quantity(), params.price()));

        BigDecimal weighted = BigDecimal.ZERO;
        for (TradingMath.SimulatedFill fill : simulations) {
            weighted = weighted.add(fill.price().multiply(fill.quantity()));
        }
        BigDecimal execPrice = Maths.div(weighted, params.quantity());
        BigDecimal notionalValue = TradingMath.notional(params.quantity(), execPrice);
        BigDecimal fee = params.feeOverride() != null ? params.feeOverride() : TradingMath.feeFor(notionalValue);
        BigDecimal collateral = params.leverage().compareTo(BigDecimal.ONE) > 0 || "SHORT".equals(params.direction())
                ? Maths.div(notionalValue, params.leverage())
                : BigDecimal.ZERO;
        String marketType = params.marketType() != null
                ? params.marketType()
                : (params.leverage().compareTo(BigDecimal.ONE) > 0 || "SHORT".equals(params.direction())
                    ? "MARGIN" : "SPOT");
        boolean opening = ("LONG".equals(params.direction()) && "buy".equals(params.side()))
                || ("SHORT".equals(params.direction()) && "sell".equals(params.side()));

        UUID assetId = assetId(params.symbol());
        UUID cashAssetId = assetId("USDC");
        walletsService.ensureWallets(params.userId(), List.of(assetId));
        return new PreparedFill(params, simulations, execPrice, notionalValue, fee, collateral,
                marketType, opening, assetId, cashAssetId);
    }

    /** Applies a prepared fill inside a transaction (shared by orders and conversions). */
    private Views.FillReceipt applyFill(PreparedFill prepared) {
        FillParams params = prepared.params();
        UUID userId = params.userId();
        UUID assetId = prepared.assetId();
        BigDecimal quantity = params.quantity();
        BigDecimal execPrice = prepared.execPrice();
        BigDecimal notionalValue = prepared.notionalValue();
        BigDecimal fee = prepared.fee();
        BigDecimal collateral = prepared.collateral();
        String marketType = prepared.marketType();
        boolean opening = prepared.opening();
        String symbol = params.symbol();
        String side = params.side();
        String direction = params.direction();
        BigDecimal leverage = params.leverage();

        Order lockedOrder = null;
        if (params.orderId() != null) {
            lockedOrder = orders.lockById(params.orderId()).orElse(null);
            if (lockedOrder == null || !"OPEN".equals(lockedOrder.status)) {
                throw Errors.conflict("Order is no longer open");
            }
        }

        Wallet cashWallet = wallets.lockByUserAndAsset(userId, prepared.cashAssetId(), "SPOT")
                .orElseThrow(() -> new IllegalStateException("Cash wallet missing for user " + userId));
        Wallet assetWallet = wallets.lockByUserAndAsset(userId, assetId, "SPOT")
                .orElseThrow(() -> new IllegalStateException("Asset wallet missing for user " + userId));

        BigDecimal cashBalance = cashWallet.balance;
        BigDecimal locked = cashWallet.lockedBalance;
        BigDecimal available = cashBalance.subtract(locked);
        BigDecimal assetBalance = assetWallet.balance;

        Position position = positions.lockOpen(userId, assetId, marketType, "OPEN", direction).orElse(null);
        if (params.closePosition() != null) {
            ClosePosition expected = params.closePosition();
            if (position == null || !position.id.equals(expected.id())
                    || position.quantity.compareTo(expected.quantity()) != 0) {
                throw Errors.conflict("Position changed before it could be closed");
            }
        }

        BigDecimal realized = BigDecimal.ZERO;
        BigDecimal finalCash = cashBalance;
        BigDecimal finalLocked = locked;
        BigDecimal finalAsset = assetBalance;

        if (opening) {
            if ("SPOT".equals(marketType)) {
                BigDecimal cost = notionalValue.add(fee);
                if (!TradingMath.withinBalance(cost, available)) {
                    throw Errors.validation("Insufficient fake cash");
                }
                finalCash = cashBalance.subtract(cost);
                if (finalCash.compareTo(locked) < 0) {
                    finalCash = locked;
                }
                finalAsset = assetBalance.add(quantity);
                ledger(userId, cashWallet, prepared.cashAssetId(), "TRADE_BUY", finalCash.subtract(cashBalance), finalCash, symbol);
                ledger(userId, assetWallet, assetId, "TRADE_BUY", quantity, finalAsset, symbol);
            } else {
                BigDecimal required = collateral.add(fee);
                if (!TradingMath.withinBalance(required, available)) {
                    throw Errors.validation("Insufficient collateral");
                }
                finalLocked = locked.add(collateral);
                finalCash = cashBalance.subtract(fee);
                if (finalCash.compareTo(finalLocked) < 0) {
                    finalCash = finalLocked;
                }
                ledger(userId, cashWallet, prepared.cashAssetId(), "MARGIN_OPEN", fee.negate(), finalCash,
                        symbol + " " + leverage.stripTrailingZeros().toPlainString() + "x");
            }
            cashWallet.balance = finalCash;
            cashWallet.lockedBalance = finalLocked;
            cashWallet.updatedAt = Instant.now();
            wallets.save(cashWallet);
            if ("SPOT".equals(marketType)) {
                assetWallet.balance = finalAsset;
                assetWallet.updatedAt = Instant.now();
                wallets.save(assetWallet);
            }
        } else {
            if (position == null || position.quantity.compareTo(quantity) < 0) {
                throw Errors.validation("Not enough open position to close");
            }
            realized = TradingMath.realizePnl(position.averageEntryPrice, execPrice, quantity, position.direction)
                    .subtract(fee);
            BigDecimal positionQty = position.quantity;
            BigDecimal release = Maths.div(Maths.nz(position.collateral).multiply(quantity), positionQty);

            if ("SPOT".equals(marketType)) {
                if (assetBalance.compareTo(quantity) < 0) {
                    throw Errors.validation("Insufficient holdings");
                }
                finalAsset = assetBalance.subtract(quantity);
                finalCash = cashBalance.add(notionalValue.subtract(fee));
                ledger(userId, assetWallet, assetId, "TRADE_SELL", quantity.negate(), finalAsset, symbol);
                ledger(userId, cashWallet, prepared.cashAssetId(), "TRADE_SELL",
                        notionalValue.subtract(fee), finalCash, symbol);
                assetWallet.balance = finalAsset;
                assetWallet.updatedAt = Instant.now();
                wallets.save(assetWallet);
            } else {
                finalLocked = locked.compareTo(release) > 0 ? locked.subtract(release) : BigDecimal.ZERO;
                finalCash = cashBalance.add(realized);
                ledger(userId, cashWallet, prepared.cashAssetId(), "MARGIN_CLOSE", realized, finalCash, symbol);
            }
            cashWallet.balance = finalCash;
            cashWallet.lockedBalance = finalLocked;
            cashWallet.updatedAt = Instant.now();
            wallets.save(cashWallet);
        }

        Position positionEntity = position;
        if (opening) {
            if (position != null) {
                BigDecimal newQty = position.quantity.add(quantity);
                BigDecimal avg = TradingMath.weightedAverage(position.quantity, position.averageEntryPrice,
                        quantity, execPrice);
                BigDecimal newCollateral = Maths.nz(position.collateral).add(collateral);
                position.quantity = newQty;
                position.averageEntryPrice = avg;
                position.collateral = newCollateral;
                position.liquidationPrice = !"SPOT".equals(marketType)
                        ? TradingMath.liquidationPrice(avg, position.leverage, direction)
                        : null;
                if (params.takeProfitPrice() != null) {
                    position.takeProfitPrice = params.takeProfitPrice();
                }
                if (params.stopLossPrice() != null) {
                    position.stopLossPrice = params.stopLossPrice();
                }
                positions.save(position);
            } else {
                Position created = new Position();
                created.user = users.getReferenceById(userId);
                created.asset = assets.getReferenceById(assetId);
                created.direction = direction;
                created.marketType = marketType;
                created.quantity = quantity;
                created.averageEntryPrice = execPrice;
                created.collateral = collateral;
                created.leverage = leverage;
                created.liquidationPrice = !"SPOT".equals(marketType)
                        ? TradingMath.liquidationPrice(execPrice, leverage, direction) : null;
                created.takeProfitPrice = params.takeProfitPrice();
                created.stopLossPrice = params.stopLossPrice();
                created.strategyTag = tagReference(params.strategyTagId());
                created.fundingRate = "PERP".equals(marketType) ? new BigDecimal("0.0001") : BigDecimal.ZERO;
                created.lastFundingAt = "PERP".equals(marketType) ? Instant.now() : null;
                created.openedAt = Instant.now();
                created.status = "OPEN";
                positionEntity = positions.saveAndFlush(created);
            }
        } else if (position != null) {
            BigDecimal remaining = position.quantity.subtract(quantity);
            if (remaining.compareTo(DUST) <= 0) {
                position.quantity = BigDecimal.ZERO;
                position.status = "CLOSED";
                position.closedAt = Instant.now();
                position.closePrice = execPrice;
                position.closeReason = params.closeReason() != null ? params.closeReason() : "MANUAL";
            } else {
                position.quantity = remaining;
                position.collateral = Maths.div(Maths.nz(position.collateral).multiply(remaining),
                        position.quantity.add(quantity));
            }
            positions.save(position);
            if ("LIQUIDATION".equals(params.closeReason())) {
                Liquidation liquidation = new Liquidation();
                liquidation.position = position;
                liquidation.user = users.getReferenceById(userId);
                liquidation.triggerPrice = execPrice;
                liquidation.loss = realized.negate();
                liquidation.collateralLost = Maths.nz(position.collateral);
                liquidation.fee = fee;
                liquidation.createdAt = Instant.now();
                liquidations.save(liquidation);
            }
        }

        Order orderEntity;
        if (params.orderId() != null) {
            lockedOrder.status = "FILLED";
            lockedOrder.filledQuantity = quantity;
            lockedOrder.averageFillPrice = execPrice;
            lockedOrder.feePaid = fee;
            lockedOrder.updatedAt = Instant.now();
            orderEntity = orders.save(lockedOrder);
        } else {
            Order created = new Order();
            created.user = users.getReferenceById(userId);
            created.asset = assets.getReferenceById(assetId);
            created.side = side.toUpperCase();
            created.direction = direction;
            created.type = params.type();
            created.marketType = marketType;
            created.quantity = quantity;
            created.status = "FILLED";
            created.filledQuantity = quantity;
            created.averageFillPrice = execPrice;
            created.feePaid = fee;
            created.leverage = leverage;
            created.takeProfitPrice = params.takeProfitPrice();
            created.stopLossPrice = params.stopLossPrice();
            created.strategyTag = tagReference(params.strategyTagId());
            created.idempotencyKey = params.idempotencyKey() != null
                    ? params.idempotencyKey()
                    : "engine-" + System.currentTimeMillis() + "-" + UUID.randomUUID();
            created.createdAt = Instant.now();
            created.updatedAt = Instant.now();
            try {
                orderEntity = orders.saveAndFlush(created);
            } catch (DataIntegrityViolationException e) {
                throw Errors.conflict("Duplicate order");
            }
        }

        List<Fill> fillRows = new ArrayList<>(prepared.simulations().size());
        for (TradingMath.SimulatedFill simulation : prepared.simulations()) {
            Fill row = new Fill();
            row.order = orderEntity;
            row.user = users.getReferenceById(userId);
            row.asset = assets.getReferenceById(assetId);
            row.position = positionEntity;
            row.side = side.toUpperCase();
            row.direction = direction;
            row.quantity = simulation.quantity();
            row.price = simulation.price();
            row.notional = TradingMath.notional(simulation.quantity(), simulation.price());
            row.fee = Maths.div(fee.multiply(simulation.quantity()), quantity);
            row.realizedPnl = opening ? null : Maths.div(realized.multiply(simulation.quantity()), quantity);
            row.isMaker = false;
            row.createdAt = Instant.now();
            fillRows.add(row);
        }
        fills.saveAll(fillRows);

        if (params.closeReason() != null && AUTO_CANCEL_REASONS.contains(params.closeReason())) {
            cancelLinkedOrders(positionEntity.id);
        }

        return new Views.FillReceipt(orderEntity.id.toString(), "FILLED", params.type(),
                execPrice.doubleValue(), notionalValue.doubleValue(), fee.doubleValue(),
                finalCash.doubleValue(), positionView(positionEntity, execPrice.doubleValue(), symbol),
                opening ? 0d : realized.doubleValue());
    }

    // ---------- trigger engine ----------

    @Scheduled(fixedDelayString = "${app.trading.engine-interval-ms:1000}")
    public void runEngine() {
        if (!engineRunning.compareAndSet(false, true)) {
            return;
        }
        try (Connection connection = dataSource.getConnection()) {
            if (!tryLock(connection)) {
                return;
            }
            try {
                checkOrders();
                checkPositions();
            } finally {
                releaseLock(connection);
            }
        } catch (Exception error) {
            log.warn("Engine tick failed: {}", error.getMessage());
        } finally {
            engineRunning.set(false);
        }
    }

    private void checkOrders() {
        List<Order> open = orders.findByStatusOrderByIdAsc("OPEN");
        for (Order order : open) {
            String symbol = order.asset.symbol;
            Views.Ticker ticker = market.getTicker(symbol);
            if (ticker == null || !Double.isFinite(ticker.price()) || ticker.price() <= 0) {
                continue;
            }
            BigDecimal mark = BigDecimal.valueOf(ticker.price());
            TriggerEvaluator.Result evaluation = TriggerEvaluator.evaluate(new TriggerEvaluator.Input(
                    order.type, order.side, mark, order.limitPrice, order.stopPrice,
                    order.trailPrice, order.trailPercent));

            if (!evaluation.triggered()) {
                if (evaluation.nextTrailPrice() != null
                        && (order.trailPrice == null || evaluation.nextTrailPrice().compareTo(order.trailPrice) != 0)) {
                    order.trailPrice = evaluation.nextTrailPrice();
                    order.updatedAt = Instant.now();
                    orders.save(order);
                }
                continue;
            }

            try {
                OrderStatuses.assertTransition(order.status, "FILLED");
                fill(new FillParams(order.user.id, symbol, "BUY".equals(order.side) ? "buy" : "sell",
                        order.quantity, evaluation.executionPrice(), order.direction, order.leverage,
                        order.type, order.id, null, order.takeProfitPrice, order.stopLossPrice,
                        tagId(order.strategyTag), null, null, null, false, null));
                cancelOcoGroup(order.id, order.parentOrderId != null ? order.parentOrderId : order.id);
                log.info("Filled trigger order {}", order.id);
            } catch (Exception error) {
                Order fresh = orders.findById(order.id).orElse(null);
                if (fresh != null && "OPEN".equals(fresh.status)) {
                    fresh.status = "REJECTED";
                    fresh.updatedAt = Instant.now();
                    orders.save(fresh);
                }
                log.warn("Rejected trigger order {}: {}", order.id, error.getMessage());
            }
        }
    }

    private void checkPositions() {
        List<Position> open = positions.findByStatusOrderByIdAsc("OPEN");
        for (Position position : open) {
            String symbol = position.asset.symbol;
            Views.Ticker ticker = market.getTicker(symbol);
            if (ticker == null || !Double.isFinite(ticker.price()) || ticker.price() <= 0) {
                continue;
            }
            BigDecimal mark = BigDecimal.valueOf(ticker.price());
            boolean isLong = "LONG".equals(position.direction);
            BigDecimal liq = position.liquidationPrice;
            BigDecimal tp = position.takeProfitPrice;
            BigDecimal sl = position.stopLossPrice;

            String reason = null;
            if (liq != null && (isLong ? mark.compareTo(liq) <= 0 : mark.compareTo(liq) >= 0)) {
                reason = "LIQUIDATION";
            } else if (sl != null && (isLong ? mark.compareTo(sl) <= 0 : mark.compareTo(sl) >= 0)) {
                reason = "STOP_LOSS";
            } else if (tp != null && (isLong ? mark.compareTo(tp) >= 0 : mark.compareTo(tp) <= 0)) {
                reason = "TAKE_PROFIT";
            }
            if (reason == null) {
                continue;
            }

            String closeReason = reason;
            try {
                fill(new FillParams(position.user.id, symbol, isLong ? "sell" : "buy", position.quantity,
                        mark, position.direction, position.leverage, "MARKET", null, null, null, null,
                        tagId(position.strategyTag), position.marketType, closeReason,
                        new ClosePosition(position.id, position.quantity), false, null));
                log.info("Closed position {}: {}", position.id, closeReason);
            } catch (Exception error) {
                log.warn("Could not close position {} ({}): {}", position.id, closeReason, error.getMessage());
            }
        }
    }

    // ---------- helpers ----------

    /**
     * Clamps a closing order that overshoots the held quantity only by float-to-decimal rounding
     * noise (e.g. a "Sell all" double that arrives 1e-18 above the stored decimal quantity).
     */
    private BigDecimal clampCloseQuantity(UUID userId, UUID assetId, String symbol, String marketType,
                                          String direction, BigDecimal requested) {
        BigDecimal capacity;
        if ("SPOT".equals(marketType)) {
            BigDecimal walletBalance = walletsService.getWallet(userId, symbol).balance;
            capacity = Maths.min(walletBalance, openPositionQuantity(userId, assetId, marketType, direction));
        } else {
            capacity = openPositionQuantity(userId, assetId, marketType, direction);
        }
        if (capacity.signum() > 0 && requested.compareTo(capacity) > 0
                && TradingMath.withinBalance(requested, capacity)) {
            return capacity;
        }
        return requested;
    }

    private BigDecimal openPositionQuantity(UUID userId, UUID assetId, String marketType, String direction) {
        return positions
                .findByUser_IdAndAsset_IdAndMarketTypeAndStatusAndDirection(
                        userId, assetId, marketType, "OPEN", direction)
                .map(position -> position.quantity)
                .orElse(BigDecimal.ZERO);
    }

    private UUID assetId(String symbol) {
        return assets.findIdBySymbol(symbol)
                .orElseThrow(() -> Errors.notFound("Unknown asset " + symbol));
    }

    private UUID parseTag(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return UUID.fromString(raw);
        } catch (IllegalArgumentException e) {
            throw Errors.validation("Invalid strategyTagId");
        }
    }

    private StrategyTag tagReference(UUID id) {
        return id == null ? null : strategyTags.getReferenceById(id);
    }

    private UUID tagId(StrategyTag tag) {
        return tag == null ? null : tag.id;
    }

    private Order newOrder(UUID userId, UUID assetId, String side, String direction, BigDecimal quantity,
                           BigDecimal leverage, String marketType, String type, String idempotencyKey,
                           UUID strategyTagId) {
        Order order = new Order();
        order.user = users.getReferenceById(userId);
        order.asset = assets.getReferenceById(assetId);
        order.side = side.toUpperCase();
        order.direction = direction;
        order.quantity = quantity;
        order.leverage = leverage;
        order.marketType = marketType;
        order.type = type;
        order.status = "OPEN";
        order.idempotencyKey = idempotencyKey;
        order.strategyTag = tagReference(strategyTagId);
        order.createdAt = Instant.now();
        order.updatedAt = Instant.now();
        return order;
    }

    private void ledger(UUID userId, Wallet wallet, UUID assetId, String type, BigDecimal amount,
                        BigDecimal balanceAfter, String memo) {
        walletsService.addLedger(userId, wallet, assetId, type, amount, balanceAfter, "ORDER", null, memo);
    }

    private void cancelOcoGroup(UUID filledOrderId, UUID rootId) {
        List<Order> rows = new ArrayList<>();
        Order root = orders.findById(rootId).orElse(null);
        if (root != null) {
            rows.add(root);
        }
        rows.addAll(orders.findByParentOrderIdAndStatus(rootId, "OPEN"));
        for (Order row : rows) {
            if (row.id.equals(filledOrderId)) {
                continue;
            }
            if (!"CANCELLED".equals(row.status)) {
                row.status = "CANCELLED";
                row.updatedAt = Instant.now();
                orders.save(row);
            }
        }
    }

    private void cancelLinkedOrders(UUID parentId) {
        if (parentId == null) {
            return;
        }
        List<Order> rows = orders.findByParentOrderIdAndStatus(parentId, "OPEN");
        for (Order row : rows) {
            row.status = "CANCELLED";
            row.updatedAt = Instant.now();
        }
        orders.saveAll(rows);
    }

    private double safePrice(String symbol, BigDecimal fallback) {
        try {
            return market.getPrice(symbol);
        } catch (RuntimeException e) {
            return fallback.doubleValue();
        }
    }

    private Views.PositionView positionView(UUID positionId, BigDecimal mark) {
        if (positionId == null) {
            return null;
        }
        Position position = positions.findById(positionId).orElse(null);
        if (position == null || !"OPEN".equals(position.status)) {
            return null;
        }
        String symbol = positions.findSymbolById(positionId).orElse(null);
        return positionView(position, mark.doubleValue(), symbol);
    }

    private Views.PositionView positionView(Position position, double mark, String symbol) {
        if (position == null || !"OPEN".equals(position.status)) {
            return null;
        }
        BigDecimal markValue = BigDecimal.valueOf(mark);
        BigDecimal quantity = position.quantity;
        BigDecimal pnl = TradingMath.unrealizedPnl(position.averageEntryPrice, markValue, quantity,
                position.direction);
        return new Views.PositionView(
                position.id.toString(),
                symbol,
                position.marketType,
                quantity.doubleValue(),
                position.averageEntryPrice.doubleValue(),
                mark,
                quantity.multiply(markValue).doubleValue(),
                pnl.doubleValue(),
                position.direction,
                position.leverage.doubleValue(),
                Time.dn(position.liquidationPrice),
                Time.dn(position.takeProfitPrice),
                Time.dn(position.stopLossPrice));
    }

    private Views.FillReceipt receiptForOrder(UUID orderId) {
        Order order = orders.findWithUserById(orderId)
                .orElseThrow(() -> Errors.notFound("Order not found"));
        Fill fill = fills.findFirstByOrder_IdOrderByCreatedAtAsc(orderId).orElse(null);
        Wallet wallet = walletsService.getWallet(order.user.id, "USDC");
        BigDecimal price = fill != null ? fill.price
                : BigDecimal.valueOf(market.getPrice("BTC"));
        Views.PositionView newPosition = fill != null && fill.position != null
                ? positionView(fill.position.id, price)
                : null;
        return new Views.FillReceipt(orderId.toString(), order.status, order.type,
                price.doubleValue(),
                fill != null ? fill.notional.doubleValue() : 0d,
                fill != null ? fill.fee.doubleValue() : 0d,
                wallet.balance.doubleValue(),
                newPosition,
                fill != null && fill.realizedPnl != null ? fill.realizedPnl.doubleValue() : 0d);
    }

    private static boolean tryLock(Connection connection) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("select get_lock(?, 0)")) {
            statement.setString(1, ENGINE_LOCK);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() && result.getInt(1) == 1;
            }
        }
    }

    private static void releaseLock(Connection connection) {
        try (PreparedStatement statement = connection.prepareStatement("select release_lock(?)")) {
            statement.setString(1, ENGINE_LOCK);
            statement.executeQuery().close();
        } catch (SQLException error) {
            log.warn("Could not release engine lock: {}", error.getMessage());
        }
    }
}
