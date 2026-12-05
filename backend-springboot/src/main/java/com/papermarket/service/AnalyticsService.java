package com.papermarket.service;

import com.papermarket.dto.Views;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface AnalyticsService {
    void onReady();

    void scheduledRefresh();

    void refresh();

    List<Views.LeaderboardEntryView> leaderboard(String period, String season, UUID viewerId);

    List<Map<String, Object>> equityHistory(UUID userId);

    List<Map<String, Object>> dailyStats(UUID userId);

    Map<String, Object> performanceSummary(UUID userId);

    List<Views.TaxLotView> taxLotReport(UUID userId, String method);

    String exportCsv(UUID userId, String type);

    void ensureSocial();

    Views.LiveLeaderboardView liveView(UUID viewerId, String sort, String symbolRaw);

    Views.TraderProfileView traderProfile(UUID viewerId, String rawUsername);
}
