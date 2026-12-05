package com.papermarket.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Set;

public final class Constants {
    public static final double TRADE_FEE_RATE = 0;
    public static final double CONVERT_FEE_RATE = 0.005;
    public static final double CONVERT_FEE_CAP_USD = 3;
    public static final double MAINTENANCE_RATE = 0.005;
    public static final BigDecimal STARTING_CASH = BigDecimal.valueOf(100);
    public static final double CASH_PER_USD = 100;
    public static final int TOPUP_MIN_USD = 1;
    public static final int TOPUP_MAX_USD = 100;

    public static final List<String> AVATAR_COLORS = List.of(
            "sky", "grape", "lime", "sunset", "rose", "mint", "gold", "ink", "ocean", "berry", "forest", "sand");
    public static final List<String> AVATAR_ACCESSORIES = List.of(
            "none", "cap", "glasses", "crown", "headphones", "party", "beanie", "bow");
    public static final Set<String> RESERVED_USERNAMES = Set.of(
            "admin", "administrator", "papermarket", "support", "help", "root", "system",
            "me", "profile", "settings", "api", "null", "undefined");

    public static final List<QuestDefinition> DAILY_QUESTS = List.of(
            new QuestDefinition("checkin", "Daily check-in", "Open PaperMarket today", "login", 1, 0.5),
            new QuestDefinition("first_trade", "First trade", "Buy or sell any coin", "trades", 1, 0.5),
            new QuestDefinition("five_trades", "Active trader", "Make 5 trades today", "trades", 5, 1),
            new QuestDefinition("explorer", "Explorer", "Trade 3 different coins", "coins", 3, 0.75),
            new QuestDefinition("big_mover", "Big mover", "Trade $250 in total today", "volume", 250, 1),
            new QuestDefinition("swap", "Swap it", "Convert one coin to another", "converts", 1, 0.5),
            new QuestDefinition("master", "Quest master", "Finish every other quest today", "completed", 6, 2));

    public static final List<String> QUEST_REWARD_COINS = List.of(
            "BTC", "ETH", "SOL", "BNB", "XRP", "DOGE", "ADA", "AVAX", "LINK", "SUI");

    private Constants() {
    }

    public record QuestDefinition(String id, String title, String description, String metric,
                                  double target, double reward) {
    }

    public static BigDecimal convertFeeUsd(BigDecimal valueUsd) {
        if (valueUsd == null || valueUsd.signum() <= 0) {
            return BigDecimal.ZERO;
        }
        BigDecimal fee = valueUsd.multiply(BigDecimal.valueOf(CONVERT_FEE_RATE));
        return fee.min(BigDecimal.valueOf(CONVERT_FEE_CAP_USD));
    }

    public static Double estimateLiquidationPrice(double entry, double leverage, String direction) {
        if (!(leverage > 1) || !(entry > 0)) {
            return null;
        }
        double base = 1 / leverage;
        return "SHORT".equals(direction)
                ? entry * (1 + base - MAINTENANCE_RATE)
                : entry * (1 - base + MAINTENANCE_RATE);
    }

    public static Double paperCashFor(int usd) {
        if (usd < TOPUP_MIN_USD || usd > TOPUP_MAX_USD) {
            return null;
        }
        return (double) usd * CASH_PER_USD;
    }

    public static BigDecimal scale18(BigDecimal value) {
        return value.setScale(18, RoundingMode.HALF_UP);
    }
}
