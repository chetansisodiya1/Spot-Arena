package com.papermarket.service;

import com.papermarket.dto.CreateGridRequest;
import com.papermarket.dto.Views;

import java.util.List;
import java.util.UUID;

public interface GridService {
    Views.GridBotView create(UUID userId, CreateGridRequest input);

    List<Views.GridBotView> list(UUID userId);

    void stop(UUID userId, UUID id);

    void tick();

    void processBatch();
}
