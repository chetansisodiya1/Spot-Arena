package com.spotarena.service;

import com.spotarena.dto.Views;

import java.util.UUID;

public interface StreaksService {
    void seedRewards();

    void checkIn(UUID userId, String activityType);

    Views.StreakView getStreak(UUID userId);
}
