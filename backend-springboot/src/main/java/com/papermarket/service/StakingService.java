package com.papermarket.service;

import com.papermarket.dto.Views;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public interface StakingService {
    void scheduledAccrue();

    void accrue();

    Views.StakingPositionView stake(UUID userId, String symbol, BigDecimal amount);

    void unstake(UUID userId, UUID id);

    List<Views.StakingPositionView> list(UUID userId);
}
