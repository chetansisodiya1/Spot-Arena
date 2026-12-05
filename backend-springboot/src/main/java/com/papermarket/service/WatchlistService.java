package com.papermarket.service;

import java.util.List;
import java.util.UUID;

public interface WatchlistService {
    List<String> list(UUID userId);

    List<String> add(UUID userId, String raw);

    List<String> remove(UUID userId, String raw);
}
