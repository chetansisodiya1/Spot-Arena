package com.papermarket.service.impl;

import com.papermarket.common.Errors;
import com.papermarket.common.PriceFeed;
import com.papermarket.dto.Views;
import com.papermarket.entity.Asset;
import com.papermarket.entity.Position;
import com.papermarket.entity.QuestClaim;
import com.papermarket.entity.Wallet;
import com.papermarket.repository.AssetRepository;
import com.papermarket.repository.OrderRepository;
import com.papermarket.repository.PositionRepository;
import com.papermarket.repository.QuestClaimRepository;
import com.papermarket.repository.UserRepository;
import com.papermarket.repository.WalletRepository;
import com.papermarket.service.QuestsService;
import com.papermarket.service.WalletService;
import com.papermarket.util.Constants;
import com.papermarket.util.Time;
import com.papermarket.util.TradingMath;


import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class QuestsServiceImpl implements QuestsService {
    private final WalletService walletsService;
    private final WalletRepository wallets;
    private final PositionRepository positions;
    private final OrderRepository orders;
    private final QuestClaimRepository claims;
    private final AssetRepository assets;
    private final UserRepository users;
    private final PriceFeed market;

    public QuestsServiceImpl(WalletService walletsService, WalletRepository wallets,
                         PositionRepository positions, OrderRepository orders,
                         QuestClaimRepository claims, AssetRepository assets,
                         UserRepository users, PriceFeed market) {
        this.walletsService = walletsService;
        this.wallets = wallets;
        this.positions = positions;
        this.orders = orders;
        this.claims = claims;
        this.assets = assets;
        this.users = users;
        this.market = market;
    }

    @Transactional(readOnly = true)
    public Views.QuestBoardView board(UUID userId) {
        String day = LocalDate.now(ZoneOffset.UTC).toString();
        Instant dayStart = Instant.parse(day + "T00:00:00Z");

        OrderRepository.QuestMetricsRow row = orders.questMetrics(userId, dayStart);
        Map<String, Double> values = new LinkedHashMap<>();
        values.put("login", 1d);
        values.put("trades", row == null ? 0d : (double) row.getTrades());
        values.put("coins", row == null ? 0d : (double) row.getCoins());
        values.put("volume", row == null || row.getVolume() == null ? 0d : row.getVolume().doubleValue());
        values.put("converts", row == null ? 0d : (double) row.getConverts());
        values.put("completed", 0d);

        List<QuestClaim> claimRows = claims.findByUser_IdAndDay(userId, day);
        Map<String, QuestClaim> paid = new LinkedHashMap<>();
        for (QuestClaim claim : claimRows) {
            paid.put(claim.questId, claim);
        }

        List<Views.QuestView> base = new ArrayList<>();
        for (Constants.QuestDefinition quest : Constants.DAILY_QUESTS) {
            if ("completed".equals(quest.metric())) {
                continue;
            }
            base.add(questView(quest, values, paid));
        }
        long doneCount = base.stream().filter(Views.QuestView::completed).count();

        List<Views.QuestView> quests = new ArrayList<>();
        for (Constants.QuestDefinition quest : Constants.DAILY_QUESTS) {
            if (!"completed".equals(quest.metric())) {
                quests.add(base.stream().filter(q -> q.id().equals(quest.id())).findFirst().orElseThrow());
                continue;
            }
            values.put("completed", (double) doneCount);
            quests.add(questView(quest, values, paid));
        }

        double unclaimed = quests.stream()
                .filter(q -> q.completed() && !q.claimed())
                .mapToDouble(Views.QuestView::reward)
                .sum();
        double earnedToday = quests.stream()
                .filter(Views.QuestView::claimed)
                .mapToDouble(Views.QuestView::reward)
                .sum();
        String resetsAt = Time.iso(dayStart.plusSeconds(86_400));
        return new Views.QuestBoardView(day, resetsAt, quests, unclaimed, earnedToday);
    }

    @Transactional
    public Views.QuestClaimView claim(UUID userId, String questId) {
        Views.QuestBoardView board = board(userId);
        Views.QuestView quest = board.quests().stream()
                .filter(q -> q.id().equals(questId))
                .findFirst()
                .orElseThrow(() -> Errors.notFound("Unknown quest"));
        if (quest.claimed()) {
            throw Errors.conflict("Already claimed today");
        }
        if (!quest.completed()) {
            throw Errors.validation("Finish the quest first");
        }

        Reward reward = pickCoin();
        BigDecimal quantity = BigDecimal.valueOf(quest.reward())
                .divide(reward.price(), 8, RoundingMode.UP);
        BigDecimal value = quantity.multiply(reward.price());

        UUID assetId = assets.findIdBySymbol(reward.symbol())
                .orElseThrow(() -> Errors.unavailable("Prices are unavailable right now. Try claiming again in a moment."));
        Asset asset = assets.findById(assetId)
                .orElseThrow(() -> Errors.unavailable("Prices are unavailable right now. Try claiming again in a moment."));

        walletsService.ensureWallets(userId);
        walletsService.ensureWallets(userId, List.of(assetId));

        QuestClaim claim = new QuestClaim();
        claim.user = users.getReferenceById(userId);
        claim.questId = questId;
        claim.day = board.day();
        claim.reward = BigDecimal.valueOf(quest.reward());
        claim.rewardSymbol = reward.symbol();
        claim.rewardQuantity = quantity;
        claim.claimedAt = Instant.now();
        try {
            claims.saveAndFlush(claim);
        } catch (DataIntegrityViolationException error) {
            throw Errors.conflict("Already claimed today");
        }

        // Same lock order as trades (all of the user's wallets), so a claim and a trade serialize.
        wallets.lockByUserAndType(userId, "SPOT");
        Wallet wallet = wallets.lockByUserAndAsset(userId, assetId, "SPOT")
                .orElseThrow(() -> Errors.unavailable("Reward wallet missing"));
        BigDecimal balance = wallet.balance.add(quantity);
        wallet.balance = balance;
        wallet.updatedAt = Instant.now();
        wallets.save(wallet);
        walletsService.addLedger(userId, wallet, assetId, "QUEST_REWARD", quantity, balance,
                "QUEST", claim.id.toString(),
                quest.title() + ": " + reward.symbol() + " worth $" + value.setScale(2, RoundingMode.HALF_UP).toPlainString());

        Position position = positions.lockOpen(userId, assetId, "SPOT", "OPEN", "LONG").orElse(null);
        if (position != null) {
            BigDecimal total = position.quantity.add(quantity);
            position.averageEntryPrice = TradingMath.weightedAverage(position.quantity,
                    position.averageEntryPrice, quantity, reward.price());
            position.quantity = total;
            positions.save(position);
        } else {
            Position created = new Position();
            created.user = users.getReferenceById(userId);
            created.asset = asset;
            created.direction = "LONG";
            created.marketType = "SPOT";
            created.quantity = quantity;
            created.averageEntryPrice = reward.price();
            created.collateral = BigDecimal.ZERO;
            created.leverage = BigDecimal.ONE;
            created.status = "OPEN";
            created.openedAt = Instant.now();
            positions.save(created);
        }

        Views.QuestBoardView after = board(userId);
        return new Views.QuestClaimView(after.day(), after.resetsAt(), after.quests(), after.unclaimed(),
                after.earnedToday(),
                new Views.QuestClaimView.Paid(reward.symbol(), quantity.doubleValue(), value.doubleValue()));
    }

    private Views.QuestView questView(Constants.QuestDefinition quest, Map<String, Double> values,
                                      Map<String, QuestClaim> paid) {
        double progress = Math.min(values.getOrDefault(quest.metric(), 0d), quest.target());
        QuestClaim claim = paid.get(quest.id());
        return new Views.QuestView(quest.id(), quest.title(), quest.description(), quest.metric(),
                quest.target(), quest.reward(), progress, progress >= quest.target(),
                claim != null, claim == null ? null : claim.rewardSymbol,
                claim == null || claim.rewardQuantity == null ? null : claim.rewardQuantity.doubleValue());
    }

    private Reward pickCoin() {
        List<Reward> priced = new ArrayList<>();
        for (String symbol : Constants.QUEST_REWARD_COINS) {
            Views.Ticker ticker = market.getTicker(symbol);
            if (ticker != null && Double.isFinite(ticker.price()) && ticker.price() > 0) {
                priced.add(new Reward(symbol, BigDecimal.valueOf(ticker.price())));
            }
        }
        if (priced.isEmpty()) {
            throw Errors.unavailable("Prices are unavailable right now. Try claiming again in a moment.");
        }
        return priced.get(ThreadLocalRandom.current().nextInt(priced.size()));
    }

    private record Reward(String symbol, BigDecimal price) {
    }
}
