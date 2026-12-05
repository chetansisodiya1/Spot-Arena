package com.papermarket.dto;

import com.papermarket.entity.Candle;

import java.util.List;
import java.util.Map;

/** Response shapes shared with the web client. Field names must match the TypeScript contract. */
public final class Views {
    private Views() {
    }

    public record Ticker(
            String symbol,
            String name,
            String iconUrl,
            double price,
            double change24h,
            double high24h,
            double low24h,
            double volume24h,
            double bid,
            double ask,
            long ts,
            String source) {
    }

    public record FeedStatus(String source, boolean stale, Long lastTickAt) {
    }

    public record CompactTicker(String symbol, double price, double change24h, double high24h,
                                double low24h, double volume24h, double bid, double ask, long ts,
                                String source) {
    }

    public record DepthLevel(double price, double quantity) {
    }

    public record DepthView(String symbol, List<DepthLevel> bids, List<DepthLevel> asks, long ts) {
    }

    public record TradeView(long id, String symbol, double price, double quantity, boolean maker, long ts) {
    }

    public record Candle(long time, double open, double high, double low, double close, double volume) {
    }

    public record StrategyTagView(String id, String name, String color) {
    }

    public record DcaPlanView(String id, String symbol, double fiatAmount, String interval,
                              String nextRunAt, String status, String tagId) {
    }

    public record DcaRunView(String id, String planId, String executedAt, String symbol, String status,
                             Double quantity, Double price, String error) {
    }

    public record TagStatsView(String id, String name, String color, long trades, long wins,
                               double realizedPnl, double unrealizedPnl) {
    }

    public record FillReceipt(String orderId, String status, String orderType, double fillPrice,
                              double notional, double fee, double newCash, PositionView newPosition,
                              double realizedPnl) {
    }

    public record OpenOrderView(String id, String symbol, String side, String type, double quantity,
                                Double price, Double stopPrice, Double takeProfitPrice,
                                Double stopLossPrice, Double trailPercent, String status, String createdAt) {
    }

    public record PositionView(String id, String symbol, String marketType, double quantity,
                               double averageEntry, double marketPrice, double marketValue,
                               double unrealizedPnl, String direction, double leverage,
                               Double liquidationPrice, Double takeProfitPrice, Double stopLossPrice) {
    }

    public record AccountView(PortfolioView portfolio, PagedView<FillView> history, List<OpenOrderView> openOrders) {
    }

    public record PortfolioView(double cash, List<PositionView> holdings, double totalEquity,
                                double unrealizedPnl, double realizedPnl) {
    }

    public record FillView(String id, String symbol, String side, double quantity, double price,
                           double notional, double fee, double realizedPnl, String createdAt) {
    }

    public record UserView(String id, String email, String username, String displayName,
                           String avatarUrl, boolean needsUsername) {
    }

    public record ProfileView(String id, String email, String username, String displayName,
                              String avatarUrl, String bio, String country, String profileVisibility,
                              boolean needsUsername, String joinedAt) {
    }

    public record TraderStatsView(Double equity, Double returnPct, Integer rank, long trades, Double winRate) {
    }

    public record TraderProfileView(String username, String displayName, String avatarUrl, String bio,
                                    String country, String joinedAt, boolean isMe, TraderStatsView stats) {
    }

    public record PagedView<T>(List<T> items, int limit, int offset, boolean hasMore) {
    }

    public record QuestDefinition(String id, String title, String description, String metric,
                                  double target, double reward) {
    }

    public record QuestView(String id, String title, String description, String metric, double target,
                            double reward, double progress, boolean completed, boolean claimed,
                            String rewardSymbol, Double rewardQuantity) {
    }

    public record QuestBoardView(String day, String resetsAt, List<QuestView> quests,
                                 double unclaimed, double earnedToday) {
    }

    public record QuestClaimView(String day, String resetsAt, List<QuestView> quests, double unclaimed,
                                 double earnedToday, Paid paid) {
        public record Paid(String symbol, double quantity, double valueUsd) {
        }
    }

    public record LiveLeaderboardEntry(int rank, String userId, String username, String displayName,
                                       String avatarUrl, double cash, double equity, double profit,
                                       double returnPct, Double holdingQty, Double holdingValue, boolean isMe) {
    }

    public record LiveLeaderboardView(String sort, String symbol, String updatedAt,
                                      List<LiveLeaderboardEntry> entries, LiveLeaderboardEntry me) {
    }

    public record ConvertQuote(String from, String to, double amount, double rate, double valueUsd,
                               double feeUsd, double receive, long quotedAt) {
    }

    public record ConvertReceipt(String from, String to, double amount, double rate, double valueUsd,
                                 double feeUsd, double receive, long quotedAt, double newFromBalance,
                                 double newToBalance) {
    }

    public record StreakView(int currentDays, int longestDays, String lastActivityDate,
                             int freezesRemaining, int totalActiveDays, int points, boolean todayActive,
                             List<StreakRewardView> rewards) {
    }

    public record StreakRewardView(String id, int daysRequired, String description, boolean claimed) {
    }

    public record StakingPositionView(String id, String symbol, double amount, double apr, double accrued,
                                      String status, String startedAt) {
    }

    public record GridBotView(String id, String symbol, double lowerPrice, double upperPrice, int gridCount,
                              double amountPerGrid, String status, double realizedPnl) {
    }

    public record LeaderboardEntryView(int rank, String userId, String username, String displayName,
                                       String avatarUrl, double equity, double pnlPct, Boolean isMe) {
    }

    public record FriendView(String id, String userId, String username, String displayName,
                             String avatarUrl, String status, String direction) {
    }

    public record TransferView(String id, String symbol, double quantity, double fee, String note,
                               String createdAt, String counterparty, String direction) {
    }

    public record PaymentConfigView(String gateway, boolean testMode, double cashPerUsd, int minUsd, int maxUsd) {
    }

    public record CheckoutView(PaymentOrderView order, String checkoutUrl) {
    }

    public record PaymentOrderView(String id, String gateway, String status, double fiatAmount,
                                   String fiatCurrency, String symbol, double cryptoQuantity,
                                   double priceAtPurchase, String checkoutUrl, String createdAt,
                                   String paidAt) {
    }

    public record AlertView(String id, String symbol, String condition, double targetValue,
                            String status, String createdAt, String triggeredAt) {
    }

    public record NotificationView(String id, String type, String title, String body, boolean read,
                                   String createdAt) {
    }

    public record ActivityView(String id, String userId, String username, String type,
                               Map<String, Object> data, String createdAt) {
    }

    public record CopyRelationshipView(String id, String leaderId, String leaderName, double allocation,
                                       String status) {
    }

    public record BadgeView(String id, String code, String name, String description, String icon,
                            String earnedAt) {
    }

    public record PerformanceView(double totalReturn, double maxDrawdown, double winRate,
                                  double profitFactor, double sharpe, double avgWin, double avgLoss,
                                  long trades, double exposurePct) {
    }

    public record TaxLotView(String symbol, double quantity, double costBasis, double proceeds,
                             double gain, String acquiredAt, String soldAt) {
    }

    public record FundingEventView(String id, String symbol, String side, double rate, double amount,
                                   String executedAt) {
    }
}
