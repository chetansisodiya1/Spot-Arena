package com.papermarket.service.impl;

import com.papermarket.common.Errors;
import com.papermarket.dto.Views;
import com.papermarket.entity.Streak;
import com.papermarket.entity.StreakActivity;
import com.papermarket.entity.StreakReward;
import com.papermarket.entity.UserStreakReward;
import com.papermarket.entity.UserStreakRewardId;
import com.papermarket.entity.Wallet;
import com.papermarket.repository.AssetRepository;
import com.papermarket.repository.StreakActivityRepository;
import com.papermarket.repository.StreakRepository;
import com.papermarket.repository.StreakRewardRepository;
import com.papermarket.repository.UserRepository;
import com.papermarket.repository.UserStreakRewardRepository;
import com.papermarket.repository.WalletRepository;
import com.papermarket.service.StreaksService;
import com.papermarket.service.WalletService;
import com.papermarket.util.StreakRules;
import com.papermarket.util.Time;


import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class StreaksServiceImpl implements StreaksService {
    private static final Logger log = LoggerFactory.getLogger(StreaksServiceImpl.class);
    private static final List<RewardSeed> REWARDS = List.of(
            new RewardSeed(7, "BONUS_CASH", new BigDecimal("25"), "7-day streak: $25 bonus"),
            new RewardSeed(30, "BONUS_CASH", new BigDecimal("150"), "30-day streak: $150 bonus"),
            new RewardSeed(100, "BONUS_CASH", new BigDecimal("1000"), "100-day streak: $1,000 bonus"));

    private final StreakRepository streaks;
    private final StreakActivityRepository activities;
    private final StreakRewardRepository rewards;
    private final UserStreakRewardRepository userRewards;
    private final WalletService walletService;
    private final WalletRepository wallets;
    private final AssetRepository assets;
    private final UserRepository users;

    public StreaksServiceImpl(StreakRepository streaks, StreakActivityRepository activities,
                          StreakRewardRepository rewards, UserStreakRewardRepository userRewards,
                          WalletService walletService, WalletRepository wallets,
                          AssetRepository assets, UserRepository users) {
        this.streaks = streaks;
        this.activities = activities;
        this.rewards = rewards;
        this.userRewards = userRewards;
        this.walletService = walletService;
        this.wallets = wallets;
        this.assets = assets;
        this.users = users;
    }

    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void seedRewards() {
        for (RewardSeed seed : REWARDS) {
            List<StreakReward> existing = rewards.findByDaysRequired(seed.days());
            StreakReward reward = existing.isEmpty() ? new StreakReward() : existing.get(0);
            reward.daysRequired = seed.days();
            reward.rewardType = seed.type();
            reward.amount = seed.amount();
            reward.description = seed.description();
            rewards.save(reward);
        }
    }

    /**
     * Records activity and advances the streak in one transaction with the streak row locked,
     * so parallel check-ins can't double-count a day or pay a milestone bonus twice.
     */
    @Transactional
    public void checkIn(UUID userId, String activityType) {
        LocalDate date = StreakRules.today();
        if (activities.findByUser_IdAndDateAndActivityType(userId, date, activityType).isPresent()) {
            return;
        }
        StreakActivity activity = new StreakActivity();
        activity.user = users.getReferenceById(userId);
        activity.date = date;
        activity.activityType = activityType;
        activity.points = 1;
        activity.createdAt = Instant.now();
        try {
            activities.saveAndFlush(activity);
        } catch (org.springframework.dao.DataIntegrityViolationException e) {
            return;
        }

        Streak current = streaks.lockById(userId).orElse(null);
        if (current == null) {
            Streak created = new Streak();
            created.userId = userId;
            created.updatedAt = Instant.now();
            streaks.saveAndFlush(created);
            current = streaks.lockById(userId).orElse(created);
        }

        StreakRules.Step next = StreakRules.nextStreak(
                new StreakRules.State(current.currentDays, current.freezesRemaining, current.lastActivityDate),
                date);

        if (next.newDay()) {
            current.currentDays = next.days();
            current.longestDays = Math.max(next.days(), current.longestDays);
            current.lastActivityDate = date;
            if (next.days() == 1) {
                current.streakStartedAt = Instant.now();
            }
            current.freezesRemaining = next.freezes();
            current.totalActiveDays = current.totalActiveDays + 1;
            current.points = current.points + 1;
        } else {
            current.points = current.points + 1;
        }
        current.updatedAt = Instant.now();
        streaks.save(current);

        if (next.newDay()) {
            awardRewards(userId, next.days());
        }
    }

    @Transactional(readOnly = true)
    public Views.StreakView getStreak(UUID userId) {
        Streak current = streaks.findById(userId).orElse(null);
        List<StreakReward> allRewards = rewards.findAllByOrderByDaysRequiredAsc();
        Set<UUID> claimedIds = new HashSet<>();
        for (UserStreakReward claimed : userRewards.findByUserId(userId)) {
            claimedIds.add(claimed.rewardId);
        }
        LocalDate today = StreakRules.today();
        List<Views.StreakRewardView> rewardViews = allRewards.stream()
                .map(reward -> new Views.StreakRewardView(reward.id.toString(), reward.daysRequired,
                        reward.description, claimedIds.contains(reward.id)))
                .toList();
        return new Views.StreakView(
                current == null ? 0 : current.currentDays,
                current == null ? 0 : current.longestDays,
                current == null ? null : Time.isoDate(current.lastActivityDate),
                current == null ? 1 : current.freezesRemaining,
                current == null ? 0 : current.totalActiveDays,
                current == null ? 0 : current.points,
                current != null && today.equals(current.lastActivityDate),
                rewardViews);
    }

    private void awardRewards(UUID userId, int days) {
        for (StreakReward reward : rewards.findByDaysRequired(days)) {
            UserStreakRewardId id = new UserStreakRewardId(userId, reward.id);
            if (userRewards.existsById(id)) {
                continue;
            }
            UserStreakReward claimed = new UserStreakReward();
            claimed.userId = userId;
            claimed.rewardId = reward.id;
            claimed.claimedAt = Instant.now();
            try {
                userRewards.saveAndFlush(claimed);
            } catch (org.springframework.dao.DataIntegrityViolationException e) {
                continue;
            }
            if ("BONUS_CASH".equals(reward.rewardType)) {
                creditBonus(userId, reward.amount, reward.description);
            }
            log.info("Awarded streak reward {} to {}", reward.id, userId);
        }
    }

    private void creditBonus(UUID userId, BigDecimal amount, String memo) {
        walletService.ensureWallets(userId);
        UUID usdcId = assets.findIdBySymbol("USDC")
                .orElseThrow(() -> Errors.notFound("USDC asset missing"));
        Wallet wallet = wallets.lockByUserAndAsset(userId, usdcId, "SPOT")
                .orElseThrow(() -> new IllegalStateException("Cash wallet missing"));
        BigDecimal balance = wallet.balance.add(amount);
        wallet.balance = balance;
        wallet.updatedAt = Instant.now();
        wallets.save(wallet);
        walletService.addLedger(userId, wallet, usdcId, "BONUS_CASH", amount, balance, "STREAK", null, memo);
    }

    private record RewardSeed(int days, String type, BigDecimal amount, String description) {
    }
}
