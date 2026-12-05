package com.papermarket.service;

import java.util.UUID;

public interface FundingService {
    void scheduled();

    int applyAll();

    int applyToUser(UUID userId);
}
