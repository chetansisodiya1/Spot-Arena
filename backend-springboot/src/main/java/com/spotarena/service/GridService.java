package com.spotarena.service;

import com.spotarena.dto.CreateGridRequest;
import com.spotarena.dto.Views;

import java.util.List;
import java.util.UUID;

public interface GridService {
    Views.GridBotView create(UUID userId, CreateGridRequest input);

    List<Views.GridBotView> list(UUID userId);

    void stop(UUID userId, UUID id);

    void tick();

    void processBatch();
}
