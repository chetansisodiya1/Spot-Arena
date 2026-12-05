package com.papermarket.controller;

import com.papermarket.service.AnalyticsService;
import com.papermarket.security.SecurityAttributes;
import com.papermarket.dto.Views;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/traders")
public class TradersController {
    private final AnalyticsService analytics;

    public TradersController(AnalyticsService analytics) {
        this.analytics = analytics;
    }

    /** Public trader profiles (leaderboard, friends). Private profiles are only visible to their owner. */
    @GetMapping("/{username}")
    public Views.TraderProfileView profile(@RequestAttribute(SecurityAttributes.USER_ATTR) Views.UserView user,
                                           @PathVariable String username) {
        return analytics.traderProfile(UUID.fromString(user.id()), username);
    }
}
