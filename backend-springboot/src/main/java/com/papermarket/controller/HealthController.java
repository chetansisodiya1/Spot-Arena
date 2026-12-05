package com.papermarket.controller;

import com.papermarket.common.PriceFeed;
import com.papermarket.dto.Views;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.lang.management.ManagementFactory;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
public class HealthController {
    private final JdbcTemplate jdbcTemplate;
    private final PriceFeed market;

    public HealthController(JdbcTemplate jdbcTemplate, PriceFeed market) {
        this.jdbcTemplate = jdbcTemplate;
        this.market = market;
    }

    @GetMapping("/health/live")
    public Map<String, Object> live() {
        return Map.of(
                "status", "ok",
                "uptimeSeconds", ManagementFactory.getRuntimeMXBean().getUptime() / 1000);
    }

    @GetMapping("/health/ready")
    public Map<String, Object> ready() {
        boolean database;
        try {
            Integer one = jdbcTemplate.queryForObject("select 1", Integer.class);
            database = one != null && one == 1;
        } catch (Exception e) {
            database = false;
        }
        Views.Ticker ticker = market.getTicker("BTC");
        Map<String, Object> feed = null;
        if (ticker != null) {
            feed = new LinkedHashMap<>();
            feed.put("source", ticker.source());
            feed.put("lastTickAt", ticker.ts());
        }

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", database ? "ok" : "degraded");
        body.put("database", database);
        body.put("feed", feed);
        return body;
    }
}
