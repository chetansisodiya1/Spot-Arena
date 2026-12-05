package com.papermarket.controller;

import com.papermarket.service.AnalyticsService;
import com.papermarket.security.SecurityAttributes;
import com.papermarket.dto.Views;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class AnalyticsController {
    private static final Set<String> SORTS = Set.of("profit", "return", "cash", "holding");

    private final AnalyticsService analytics;

    public AnalyticsController(AnalyticsService analytics) {
        this.analytics = analytics;
    }

    /** Live leaderboard: ?sort=profit|return|cash|holding&symbol=BTC */
    @GetMapping("/leaderboard/live")
    public Views.LiveLeaderboardView liveLeaderboard(
            @RequestAttribute(SecurityAttributes.USER_ATTR) Views.UserView user,
            @RequestParam(defaultValue = "profit") String sort,
            @RequestParam(required = false) String symbol) {
        analytics.ensureSocial();
        String normalized = SORTS.contains(sort) ? sort : "profit";
        return analytics.liveView(UUID.fromString(user.id()), normalized, symbol);
    }

    @GetMapping("/leaderboard")
    public List<Views.LeaderboardEntryView> leaderboard(
            @RequestAttribute(SecurityAttributes.USER_ATTR) Views.UserView user,
            @RequestParam(defaultValue = "ALLTIME") String period,
            @RequestParam(defaultValue = "ALLTIME") String season) {
        return analytics.leaderboard(period, season, UUID.fromString(user.id()));
    }

    @GetMapping("/analytics/equity")
    public List<Map<String, Object>> equity(@RequestAttribute(SecurityAttributes.USER_ATTR) Views.UserView user) {
        return analytics.equityHistory(UUID.fromString(user.id()));
    }

    @GetMapping("/analytics/daily")
    public List<Map<String, Object>> daily(@RequestAttribute(SecurityAttributes.USER_ATTR) Views.UserView user) {
        return analytics.dailyStats(UUID.fromString(user.id()));
    }

    @GetMapping("/analytics/performance")
    public Map<String, Object> performance(@RequestAttribute(SecurityAttributes.USER_ATTR) Views.UserView user) {
        return analytics.performanceSummary(UUID.fromString(user.id()));
    }

    @GetMapping("/analytics/tax-lots")
    public List<Views.TaxLotView> taxLots(@RequestAttribute(SecurityAttributes.USER_ATTR) Views.UserView user,
                                          @RequestParam(defaultValue = "FIFO") String method) {
        return analytics.taxLotReport(UUID.fromString(user.id()), method);
    }

    @GetMapping("/analytics/export/{type}")
    public ResponseEntity<String> export(@RequestAttribute(SecurityAttributes.USER_ATTR) Views.UserView user,
                                         @PathVariable String type) {
        String csv = analytics.exportCsv(UUID.fromString(user.id()), type);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(csv);
    }
}
