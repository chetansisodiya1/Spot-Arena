package com.papermarket.service.impl;

import com.papermarket.common.Errors;
import com.papermarket.common.PriceFeed;
import com.papermarket.configuration.AppProperties;
import com.papermarket.dto.Views;
import com.papermarket.entity.Asset;
import com.papermarket.entity.DailyStat;
import com.papermarket.entity.DailyStatId;
import com.papermarket.entity.EquitySnapshot;
import com.papermarket.entity.Fill;
import com.papermarket.entity.LeaderboardEntry;
import com.papermarket.entity.User;
import com.papermarket.repository.AssetRepository;
import com.papermarket.repository.DailyStatRepository;
import com.papermarket.repository.EquitySnapshotRepository;
import com.papermarket.repository.FillRepository;
import com.papermarket.repository.LeaderboardEntryRepository;
import com.papermarket.repository.LedgerEntryRepository;
import com.papermarket.repository.PositionRepository;
import com.papermarket.repository.UserRepository;
import com.papermarket.repository.WalletRepository;
import com.papermarket.service.AnalyticsService;
import com.papermarket.util.AnalyticsMath;
import com.papermarket.util.Constants;
import com.papermarket.util.Time;
import com.papermarket.util.TradingMath;


import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class AnalyticsServiceImpl implements AnalyticsService {
    private static final Logger log = LoggerFactory.getLogger(AnalyticsServiceImpl.class);
    private static final List<String> EXTERNAL_FLOWS = List.of(
            "ADJUSTMENT", "TOPUP", "QUEST_REWARD", "BONUS_CASH", "TRANSFER_IN", "TRANSFER_OUT");
    private static final List<String> SEASON_FLOWS = List.of(
            "TOPUP", "QUEST_REWARD", "BONUS_CASH", "TRANSFER_IN", "TRANSFER_OUT");
    private static final long SNAPSHOT_EVERY_MS = 15L * 60_000;
    private static final long LIVE_CACHE_MS = 5_000;
    private static final int PAGE = 100;

    private final PriceFeed market;
    private final UserRepository users;
    private final AssetRepository assets;
    private final WalletRepository wallets;
    private final PositionRepository positions;
    private final FillRepository fills;
    private final LedgerEntryRepository ledger;
    private final EquitySnapshotRepository snapshots;
    private final DailyStatRepository dailyStats;
    private final LeaderboardEntryRepository leaderboard;
    private final AppProperties props;
    private final TransactionTemplate transaction;

    private final Map<UUID, Long> lastSnapshotAt = new HashMap<>();
    private boolean snapshotTimesLoaded = false;
    private List<LiveRow> liveCache;
    private long liveCacheAt = 0;

    public AnalyticsServiceImpl(PriceFeed market, UserRepository users, AssetRepository assets,
                            WalletRepository wallets, PositionRepository positions, FillRepository fills,
                            LedgerEntryRepository ledger, EquitySnapshotRepository snapshots,
                            DailyStatRepository dailyStats, LeaderboardEntryRepository leaderboard,
                            AppProperties props, PlatformTransactionManager transactionManager) {
        this.market = market;
        this.users = users;
        this.assets = assets;
        this.wallets = wallets;
        this.positions = positions;
        this.fills = fills;
        this.ledger = ledger;
        this.snapshots = snapshots;
        this.dailyStats = dailyStats;
        this.leaderboard = leaderboard;
        this.props = props;
        this.transaction = new TransactionTemplate(transactionManager);
    }

    @EventListener(ApplicationReadyEvent.class)
    public void onReady() {
        refresh();
    }

    @Scheduled(fixedDelay = 60_000, initialDelay = 60_000)
    public void scheduledRefresh() {
        refresh();
    }

    /**
     * Runs every minute. Uses grouped queries and maps (no per-user scans of whole tables), writes
     * snapshots on a 15-minute cadence, and computes season baselines from the earliest snapshot.
     */
    public void refresh() {
        try {
            Instant now = Instant.now();
            LocalDate date = LocalDate.now(ZoneOffset.UTC);
            Instant dayStart = date.atStartOfDay(ZoneOffset.UTC).toInstant();

            List<User> allUsers = users.findAll();
            List<Asset> assetRows = assets.findAll();
            Map<UUID, String> symbolById = new HashMap<>();
            UUID usdcId = null;
            for (Asset asset : assetRows) {
                symbolById.put(asset.id, asset.symbol);
                if ("USDC".equals(asset.symbol)) {
                    usdcId = asset.id;
                }
            }

            Map<UUID, Cash> cashBy = new HashMap<>();
            for (WalletRepository.CashRow row : wallets.findCashRows()) {
                cashBy.put(row.getUserId(), new Cash(row.getBalance(), row.getLockedBalance()));
            }

            Map<UUID, List<PositionRepository.OpenPositionRow>> positionsBy = new HashMap<>();
            for (PositionRepository.OpenPositionRow row : positions.findOpenPositionRows()) {
                positionsBy.computeIfAbsent(row.getUserId(), key -> new ArrayList<>()).add(row);
            }

            Map<UUID, BigDecimal> realizedBy = new HashMap<>();
            for (FillRepository.RealizedRow row : fills.sumRealizedByUser()) {
                realizedBy.put(row.getUserId(), row.getRealized());
            }

            Map<UUID, FillRepository.DailyRow> dayBy = new HashMap<>();
            for (FillRepository.DailyRow row : fills.dailyStatsByUser(dayStart)) {
                dayBy.put(row.getUserId(), row);
            }

            List<EquityRow> rows = new ArrayList<>();
            for (User user : allUsers) {
                if (user.deletedAt != null) {
                    continue;
                }
                Cash cash = cashBy.getOrDefault(user.id, new Cash(BigDecimal.ZERO, BigDecimal.ZERO));
                BigDecimal spotValue = BigDecimal.ZERO;
                BigDecimal leveragedPnl = BigDecimal.ZERO;
                BigDecimal unrealized = BigDecimal.ZERO;
                for (PositionRepository.OpenPositionRow position : positionsBy.getOrDefault(user.id, List.of())) {
                    Double mark = tickerPrice(position.getSymbol());
                    if (mark == null) {
                        continue;
                    }
                    BigDecimal markValue = BigDecimal.valueOf(mark);
                    BigDecimal pnl = TradingMath.unrealizedPnl(position.getAverageEntryPrice(), markValue,
                            position.getQuantity(), position.getDirection());
                    unrealized = unrealized.add(pnl);
                    if ("MARGIN".equals(position.getMarketType()) || "PERP".equals(position.getMarketType())) {
                        leveragedPnl = leveragedPnl.add(pnl);
                    } else {
                        spotValue = spotValue.add(position.getQuantity().multiply(markValue));
                    }
                }
                BigDecimal equity = cash.balance.add(spotValue).add(leveragedPnl);
                rows.add(new EquityRow(user.id, equity, cash.balance, spotValue, unrealized,
                        realizedBy.getOrDefault(user.id, BigDecimal.ZERO), cash.locked));
            }

            // Equity snapshots on a 15-minute cadence per user.
            if (!snapshotTimesLoaded) {
                for (EquitySnapshotRepository.LatestRow latest : snapshots.findLatestPerUser()) {
                    lastSnapshotAt.put(latest.getUserId(), latest.getCapturedAt().toEpochMilli());
                }
                snapshotTimesLoaded = true;
            }
            List<EquitySnapshot> due = new ArrayList<>();
            for (EquityRow row : rows) {
                long last = lastSnapshotAt.getOrDefault(row.userId, 0L);
                if (now.toEpochMilli() - last < SNAPSHOT_EVERY_MS) {
                    continue;
                }
                EquitySnapshot snapshot = new EquitySnapshot();
                snapshot.user = users.getReferenceById(row.userId);
                snapshot.totalEquity = row.equity;
                snapshot.cash = row.cash;
                snapshot.holdingsValue = row.holdingsValue;
                snapshot.unrealizedPnl = row.unrealized;
                snapshot.realizedPnl = row.realized;
                snapshot.marginLocked = row.marginLocked;
                snapshot.capturedAt = now;
                due.add(snapshot);
            }
            if (!due.isEmpty()) {
                snapshots.saveAll(due);
                for (EquityRow row : rows) {
                    if (now.toEpochMilli() - lastSnapshotAt.getOrDefault(row.userId, 0L) >= SNAPSHOT_EVERY_MS) {
                        lastSnapshotAt.put(row.userId, now.toEpochMilli());
                    }
                }
            }

            // Daily stats: the day's starting equity is kept from the first write.
            for (EquityRow row : rows) {
                FillRepository.DailyRow day = dayBy.get(row.userId);
                DailyStatId id = new DailyStatId(row.userId, date);
                DailyStat stat = dailyStats.findById(id).orElse(null);
                if (stat == null) {
                    stat = new DailyStat();
                    stat.userId = row.userId;
                    stat.date = date;
                    stat.startingEquity = row.equity;
                    stat.endingEquity = row.equity;
                    stat.dailyPnl = BigDecimal.ZERO;
                } else {
                    stat.endingEquity = row.equity;
                    stat.dailyPnl = row.equity.subtract(stat.startingEquity);
                }
                stat.tradesCount = day == null ? 0 : (int) day.getTrades();
                stat.wins = day == null ? 0 : (int) day.getWins();
                stat.losses = day == null ? 0 : (int) day.getLosses();
                stat.feesPaid = day == null ? BigDecimal.ZERO : day.getFees();
                stat.volume = day == null ? BigDecimal.ZERO : day.getVolume();
                dailyStats.save(stat);
            }

            if (!props.getFeatures().isSocial()) {
                return;
            }

            // Season leaderboards (used for profile stats). Ranked by return, deposits excluded.
            Set<UUID> publicIds = new HashSet<>();
            for (User user : allUsers) {
                if ("public".equals(user.profileVisibility) && user.deletedAt == null) {
                    publicIds.add(user.id);
                }
            }
            List<EquityRow> ranked = rows.stream().filter(row -> publicIds.contains(row.userId)).toList();
            List<LedgerEntryRepository.FlowRow> flows = publicIds.isEmpty()
                    ? List.of() : ledger.findFlows(publicIds, SEASON_FLOWS);

            Map<String, Long> seasons = new LinkedHashMap<>();
            seasons.put("ALLTIME", 0L);
            seasons.put("WEEKLY", now.toEpochMilli() - 7L * 86_400_000);
            seasons.put("MONTHLY", now.toEpochMilli() - 30L * 86_400_000);

            List<LeaderboardEntry> entries = new ArrayList<>();
            for (Map.Entry<String, Long> season : seasons.entrySet()) {
                Instant since = Instant.ofEpochMilli(season.getValue());
                Map<UUID, EquitySnapshot> baselines = new HashMap<>();
                for (EquitySnapshot snapshot : snapshots.findByCapturedAtGreaterThanEqualOrderByCapturedAtAsc(since)) {
                    baselines.putIfAbsent(snapshot.user.id, snapshot);
                }
                List<SeasonRow> seasonRows = new ArrayList<>();
                for (EquityRow row : ranked) {
                    EquitySnapshot base = baselines.get(row.userId);
                    BigDecimal baseline = base == null ? Constants.STARTING_CASH : base.totalEquity;
                    Instant start = base == null ? since : base.capturedAt;
                    BigDecimal deposits = BigDecimal.ZERO;
                    for (LedgerEntryRepository.FlowRow flow : flows) {
                        if (!flow.getUserId().equals(row.userId) || !flow.getCreatedAt().isAfter(start)) {
                            continue;
                        }
                        deposits = deposits.add(flow.getAmount().multiply(price(flow.getSymbol(), 0)));
                    }
                    BigDecimal invested = baseline.add(deposits);
                    BigDecimal pnlPct = invested.signum() > 0
                            ? row.equity.subtract(invested).divide(invested, MathContext.DECIMAL128)
                            .multiply(BigDecimal.valueOf(100))
                            : BigDecimal.ZERO;
                    seasonRows.add(new SeasonRow(row.userId, row.equity, pnlPct));
                }
                seasonRows.sort(Comparator.comparing(SeasonRow::pnlPct).reversed()
                        .thenComparing(Comparator.comparing(SeasonRow::equity).reversed()));
                for (int index = 0; index < seasonRows.size(); index += 1) {
                    SeasonRow row = seasonRows.get(index);
                    LeaderboardEntry entry = new LeaderboardEntry();
                    entry.user = users.getReferenceById(row.userId);
                    entry.period = "ALLTIME";
                    entry.season = season.getKey();
                    entry.rank = index + 1;
                    entry.equity = row.equity;
                    entry.pnlPct = row.pnlPct;
                    entry.updatedAt = now;
                    entries.add(entry);
                }
            }

            transaction.executeWithoutResult(status -> {
                leaderboard.deleteAllInBatch();
                if (!entries.isEmpty()) {
                    leaderboard.saveAll(entries);
                }
            });
        } catch (RuntimeException e) {
            log.warn("Analytics refresh failed: {}", e.getMessage());
        }
    }

    public List<Views.LeaderboardEntryView> leaderboard(String period, String season, UUID viewerId) {
        requireSocial();
        List<Views.LeaderboardEntryView> result = new ArrayList<>();
        for (LeaderboardEntry entry : leaderboard.findTop50ByPeriodAndSeasonOrderByRankAsc(period, season)) {
            User user = entry.user;
            result.add(new Views.LeaderboardEntryView(
                    entry.rank, user.id.toString(), user.username, user.displayName, user.avatarUrl,
                    entry.equity.doubleValue(), entry.pnlPct.doubleValue(),
                    viewerId != null && user.id.equals(viewerId)));
        }
        return result;
    }

    public List<Map<String, Object>> equityHistory(UUID userId) {
        List<EquitySnapshot> rows = snapshots.findByUser_IdOrderByCapturedAtDesc(userId);
        List<Map<String, Object>> result = new ArrayList<>();
        int limit = Math.min(120, rows.size());
        for (int index = 0; index < limit; index += 1) {
            EquitySnapshot row = rows.get(index);
            Map<String, Object> point = new LinkedHashMap<>();
            point.put("capturedAt", Time.iso(row.capturedAt));
            point.put("equity", row.totalEquity.doubleValue());
            result.add(point);
        }
        return result;
    }

    public List<Map<String, Object>> dailyStats(UUID userId) {
        LocalDate from = LocalDate.now(ZoneOffset.UTC).minusDays(30);
        List<DailyStat> rows = dailyStats.findByUserIdAndDateGreaterThanEqualOrderByDateAsc(userId, from);
        List<Map<String, Object>> result = new ArrayList<>();
        for (int index = rows.size() - 1; index >= 0; index -= 1) {
            DailyStat row = rows.get(index);
            Map<String, Object> point = new LinkedHashMap<>();
            point.put("date", Time.isoDate(row.date));
            point.put("pnl", row.dailyPnl.doubleValue());
            point.put("trades", row.tradesCount);
            result.add(point);
        }
        return result;
    }

    public Map<String, Object> performanceSummary(UUID userId) {
        List<EquitySnapshot> snapshotRows = snapshots.findByUser_IdOrderByCapturedAtDesc(userId);
        List<AnalyticsMath.EquityPoint> points = new ArrayList<>();
        int limit = Math.min(500, snapshotRows.size());
        for (int index = limit - 1; index >= 0; index -= 1) {
            points.add(new AnalyticsMath.EquityPoint(snapshotRows.get(index).totalEquity));
        }

        List<com.papermarket.entity.Fill> fillRows = fills.findByUser_IdOrderByCreatedAtAsc(userId);
        List<BigDecimal> realized = new ArrayList<>();
        Set<LocalDate> activeDays = new HashSet<>();
        Instant firstFill = Instant.now();
        for (com.papermarket.entity.Fill fill : fillRows) {
            if (fill.realizedPnl != null) {
                realized.add(fill.realizedPnl);
            }
            activeDays.add(fill.createdAt.atZone(ZoneOffset.UTC).toLocalDate());
            if (fill.createdAt.isBefore(firstFill)) {
                firstFill = fill.createdAt;
            }
        }
        int totalDays = (int) Math.max(1,
                Math.ceil(ChronoUnit.MILLIS.between(firstFill, Instant.now()) / 86_400_000.0));
        Views.PerformanceView summary = AnalyticsMath.performance(points, realized, activeDays.size(), totalDays);

        Map<String, String> symbolById = new LinkedHashMap<>();
        for (Asset asset : assets.findAll()) {
            symbolById.put(asset.id.toString(), asset.symbol);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("totalReturn", summary.totalReturn());
        result.put("maxDrawdown", summary.maxDrawdown());
        result.put("winRate", summary.winRate());
        result.put("profitFactor", summary.profitFactor());
        result.put("sharpe", summary.sharpe());
        result.put("avgWin", summary.avgWin());
        result.put("avgLoss", summary.avgLoss());
        result.put("trades", summary.trades());
        result.put("exposurePct", summary.exposurePct());
        result.put("symbolById", symbolById);
        return result;
    }

    public List<Views.TaxLotView> taxLotReport(UUID userId, String method) {
        List<AnalyticsMath.FillLike> rows = new ArrayList<>();
        for (com.papermarket.entity.Fill fill : fills.findByUser_IdOrderByCreatedAtAsc(userId)) {
            rows.add(new AnalyticsMath.FillLike(
                    fill.asset.symbol, fill.side, fill.quantity, fill.price, fill.fee, fill.createdAt));
        }
        return AnalyticsMath.taxLots(rows, "LIFO".equals(method) ? "LIFO" : "FIFO");
    }

    public String exportCsv(UUID userId, String type) {
        StringBuilder csv = new StringBuilder();
        if ("fills".equals(type)) {
            csv.append("time,symbol,side,quantity,price,notional,fee,realized_pnl");
            List<com.papermarket.entity.Fill> rows = fills.findByUser_IdOrderByCreatedAtAsc(userId);
            for (int index = rows.size() - 1; index >= 0; index -= 1) {
                com.papermarket.entity.Fill fill = rows.get(index);
                csv.append('\n').append(Time.iso(fill.createdAt)).append(',').append(fill.asset.symbol)
                        .append(',').append(fill.side).append(',').append(fill.quantity)
                        .append(',').append(fill.price).append(',').append(fill.notional)
                        .append(',').append(fill.fee).append(',')
                        .append(fill.realizedPnl == null ? "0" : fill.realizedPnl);
            }
            return csv.toString();
        }
        if ("equity".equals(type)) {
            csv.append("time,equity,cash,holdings_value,unrealized_pnl,realized_pnl");
            for (EquitySnapshot row : snapshots.findByUser_IdOrderByCapturedAtAsc(userId)) {
                csv.append('\n').append(Time.iso(row.capturedAt)).append(',').append(row.totalEquity)
                        .append(',').append(row.cash).append(',').append(row.holdingsValue)
                        .append(',').append(row.unrealizedPnl).append(',').append(row.realizedPnl);
            }
            return csv.toString();
        }
        csv.append("date,starting_equity,ending_equity,daily_pnl,trades,wins,losses,fees,volume");
        for (DailyStat row : dailyStats.findByUserIdOrderByDateAsc(userId)) {
            csv.append('\n').append(Time.isoDate(row.date)).append(',').append(row.startingEquity)
                    .append(',').append(row.endingEquity).append(',').append(row.dailyPnl)
                    .append(',').append(row.tradesCount).append(',').append(row.wins)
                    .append(',').append(row.losses).append(',').append(row.feesPaid)
                    .append(',').append(row.volume);
        }
        return csv.toString();
    }

    public void ensureSocial() {
        requireSocial();
    }

    public Views.LiveLeaderboardView liveView(UUID viewerId, String sort, String symbolRaw) {
        String symbol = "holding".equals(sort) ? market.normalizeSymbol(
                symbolRaw == null || symbolRaw.isBlank() ? "BTC" : symbolRaw) : null;
        List<LiveRow> rows = computeLiveRows();

        List<LiveEntry> keyed = new ArrayList<>();
        for (LiveRow row : rows) {
            BigDecimal qty = symbol == null ? BigDecimal.ZERO
                    : row.holdings.getOrDefault(symbol, BigDecimal.ZERO);
            double holdingQty = qty.doubleValue();
            double holdingValue = symbol == null ? 0 : price(symbol, 0).multiply(qty).doubleValue();
            keyed.add(new LiveEntry(row, holdingQty, holdingValue));
        }
        if ("holding".equals(sort)) {
            keyed.removeIf(entry -> entry.holdingQty <= 0);
        }
        Comparator<LiveEntry> comparator = switch (sort) {
            case "return" -> Comparator.comparingDouble(LiveEntry::returnPct);
            case "cash" -> Comparator.comparingDouble(entry -> entry.row.cash);
            case "holding" -> Comparator.comparingDouble(LiveEntry::holdingQty);
            default -> Comparator.comparingDouble(entry -> entry.row.profit);
        };
        keyed.sort(comparator.reversed()
                .thenComparing(Comparator.comparingDouble((LiveEntry entry) -> entry.row.equity).reversed()));

        List<Views.LiveLeaderboardEntry> ranked = new ArrayList<>();
        for (int index = 0; index < keyed.size(); index += 1) {
            LiveEntry entry = keyed.get(index);
            LiveRow row = entry.row;
            ranked.add(new Views.LiveLeaderboardEntry(
                    index + 1, row.userId.toString(), row.username, row.displayName, row.avatarUrl,
                    row.cash, row.equity, row.profit, row.returnPct,
                    symbol == null ? null : entry.holdingQty,
                    symbol == null ? null : entry.holdingValue,
                    row.userId.equals(viewerId)));
        }
        List<Views.LiveLeaderboardEntry> page = ranked.size() > PAGE ? ranked.subList(0, PAGE) : ranked;
        Views.LiveLeaderboardEntry me = page.stream().filter(Views.LiveLeaderboardEntry::isMe)
                .findFirst().orElse(null);
        if (me == null) {
            me = ranked.stream().filter(Views.LiveLeaderboardEntry::isMe).findFirst().orElse(null);
        }
        return new Views.LiveLeaderboardView(
                sort, symbol, Time.iso(Instant.ofEpochMilli(liveCacheAt)), page, me);
    }

    public Views.TraderProfileView traderProfile(UUID viewerId, String rawUsername) {
        String username = rawUsername.trim().toLowerCase();
        User user = users.findByUsernameIgnoreCase(username).orElse(null);
        boolean isMe = user != null && user.id.equals(viewerId);
        if (user == null || user.deletedAt != null
                || (!isMe && !"public".equals(user.profileVisibility))) {
            throw Errors.notFound("Trader not found");
        }

        Views.LiveLeaderboardEntry live = null;
        EquitySnapshot snapshot = null;
        if ("public".equals(user.profileVisibility)) {
            Views.LiveLeaderboardView board = liveView(user.id, "profit", null);
            live = board.entries().stream().filter(Views.LiveLeaderboardEntry::isMe)
                    .findFirst().orElse(board.me());
        } else {
            snapshot = snapshots.findFirstByUser_IdOrderByCapturedAtDesc(user.id);
        }

        long trades = fills.countByUser_Id(user.id);
        long closed = fills.countClosedByUser_Id(user.id);
        long wins = fills.countWinsByUser_Id(user.id);
        Double winRate = closed > 0 ? (double) wins / closed * 100 : null;
        Double equity = live != null ? live.equity()
                : snapshot != null ? snapshot.totalEquity.doubleValue() : null;
        Double returnPct = live != null ? live.returnPct() : null;
        Integer rank = props.getFeatures().isSocial() && live != null ? live.rank() : null;

        return new Views.TraderProfileView(
                user.username, user.displayName, user.avatarUrl, user.bio, user.country,
                Time.iso(user.createdAt), isMe,
                new Views.TraderStatsView(equity, returnPct, rank, trades, winRate));
    }

    private List<LiveRow> computeLiveRows() {
        long now = System.currentTimeMillis();
        if (liveCache != null && now - liveCacheAt < LIVE_CACHE_MS) {
            return liveCache;
        }
        List<User> people = users.findAll().stream()
                .filter(user -> "public".equals(user.profileVisibility) && user.deletedAt == null)
                .toList();
        if (people.isEmpty()) {
            liveCache = List.of();
            liveCacheAt = now;
            return liveCache;
        }
        Set<UUID> ids = new HashSet<>();
        for (User person : people) {
            ids.add(person.id);
        }

        Map<UUID, BigDecimal> cash = new HashMap<>();
        for (WalletRepository.CashRow row : wallets.findCashRows()) {
            if (ids.contains(row.getUserId())) {
                cash.put(row.getUserId(), row.getBalance());
            }
        }
        Map<UUID, BigDecimal> invested = new HashMap<>();
        for (LedgerEntryRepository.FlowRow flow : ledger.findFlows(ids, EXTERNAL_FLOWS)) {
            invested.merge(flow.getUserId(), flow.getAmount().multiply(price(flow.getSymbol(), 0)),
                    BigDecimal::add);
        }

        Map<UUID, BigDecimal> spot = new HashMap<>();
        Map<UUID, BigDecimal> margin = new HashMap<>();
        Map<UUID, Map<String, BigDecimal>> holdings = new HashMap<>();
        for (PositionRepository.OpenPositionRow position : positions.findOpenPositionRows()) {
            if (!ids.contains(position.getUserId())) {
                continue;
            }
            BigDecimal mark = price(position.getSymbol(), position.getAverageEntryPrice().doubleValue());
            if ("MARGIN".equals(position.getMarketType()) || "PERP".equals(position.getMarketType())) {
                BigDecimal pnl = TradingMath.unrealizedPnl(position.getAverageEntryPrice(), mark,
                        position.getQuantity(), position.getDirection());
                margin.merge(position.getUserId(), pnl, BigDecimal::add);
            } else {
                spot.merge(position.getUserId(), position.getQuantity().multiply(mark), BigDecimal::add);
            }
            if ("LONG".equals(position.getDirection()) && "SPOT".equals(position.getMarketType())) {
                holdings.computeIfAbsent(position.getUserId(), key -> new HashMap<>())
                        .merge(position.getSymbol(), position.getQuantity(), BigDecimal::add);
            }
        }

        List<LiveRow> rows = new ArrayList<>();
        for (User person : people) {
            BigDecimal userCash = cash.getOrDefault(person.id, BigDecimal.ZERO);
            BigDecimal equity = userCash
                    .add(spot.getOrDefault(person.id, BigDecimal.ZERO))
                    .add(margin.getOrDefault(person.id, BigDecimal.ZERO));
            BigDecimal putIn = invested.getOrDefault(person.id, Constants.STARTING_CASH);
            BigDecimal profit = equity.subtract(putIn);
            double returnPct = putIn.signum() > 0
                    ? profit.divide(putIn, MathContext.DECIMAL128).multiply(BigDecimal.valueOf(100)).doubleValue()
                    : 0;
            rows.add(new LiveRow(person.id, person.username, person.displayName, person.avatarUrl,
                    userCash.doubleValue(), equity.doubleValue(), profit.doubleValue(), returnPct,
                    holdings.getOrDefault(person.id, Map.of())));
        }
        liveCache = rows;
        liveCacheAt = now;
        return rows;
    }

    private BigDecimal price(String symbol, double fallback) {
        if ("USDC".equals(symbol)) {
            return BigDecimal.ONE;
        }
        Double live = tickerPrice(symbol);
        return live != null && live > 0 ? BigDecimal.valueOf(live) : BigDecimal.valueOf(fallback);
    }

    private Double tickerPrice(String symbol) {
        Views.Ticker ticker = market.getTicker(symbol);
        return ticker == null ? null : ticker.price();
    }

    private void requireSocial() {
        if (!props.getFeatures().isSocial()) {
            throw Errors.notFound("Not found");
        }
    }

    private record Cash(BigDecimal balance, BigDecimal locked) {
    }

    private record EquityRow(UUID userId, BigDecimal equity, BigDecimal cash, BigDecimal holdingsValue,
                             BigDecimal unrealized, BigDecimal realized, BigDecimal marginLocked) {
    }

    private record SeasonRow(UUID userId, BigDecimal equity, BigDecimal pnlPct) {
    }

    private record LiveRow(UUID userId, String username, String displayName, String avatarUrl,
                           double cash, double equity, double profit, double returnPct,
                           Map<String, BigDecimal> holdings) {
    }

    private record LiveEntry(LiveRow row, double holdingQty, double holdingValue) {
        double returnPct() {
            return row.returnPct;
        }
    }
}
