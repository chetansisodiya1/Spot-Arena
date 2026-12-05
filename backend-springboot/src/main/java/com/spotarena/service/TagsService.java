package com.spotarena.service;

import com.spotarena.dto.Views;

import java.util.List;
import java.util.UUID;

public interface TagsService {
    List<Views.StrategyTagView> list(UUID userId);

    Views.StrategyTagView create(UUID userId, String name, String color);

    void remove(UUID userId, UUID id);

    List<Views.TagStatsView> stats(UUID userId);
}
