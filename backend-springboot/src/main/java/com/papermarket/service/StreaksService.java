package com.papermarket.service;

import com.papermarket.dto.Views;

import java.util.UUID;

public interface StreaksService {
    void seedRewards();

    void checkIn(UUID userId, String activityType);

    Views.StreakView getStreak(UUID userId);
}
