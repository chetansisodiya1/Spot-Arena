package com.papermarket.controller;

import com.papermarket.security.SecurityAttributes;
import com.papermarket.dto.CheckInRequest;
import com.papermarket.service.StreaksService;
import com.papermarket.dto.Views;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/streak")
public class StreaksController {
    private final StreaksService streaks;

    public StreaksController(StreaksService streaks) {
        this.streaks = streaks;
    }

    @GetMapping
    public Views.StreakView get(@RequestAttribute(SecurityAttributes.USER_ATTR) Views.UserView user) {
        return streaks.getStreak(UUID.fromString(user.id()));
    }

    @PostMapping("/checkin")
    public Views.StreakView checkIn(@RequestAttribute(SecurityAttributes.USER_ATTR) Views.UserView user,
                                    @Valid @RequestBody CheckInRequest request) {
        UUID userId = UUID.fromString(user.id());
        streaks.checkIn(userId, request.activityType);
        return streaks.getStreak(userId);
    }
}
