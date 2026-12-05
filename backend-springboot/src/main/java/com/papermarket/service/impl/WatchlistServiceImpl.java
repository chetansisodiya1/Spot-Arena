package com.papermarket.service.impl;

import com.papermarket.common.Errors;
import com.papermarket.entity.WatchlistItem;
import com.papermarket.repository.UserRepository;
import com.papermarket.repository.WatchlistItemRepository;
import com.papermarket.service.MarketService;
import com.papermarket.service.WatchlistService;


import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class WatchlistServiceImpl implements WatchlistService {
    private static final int MAX_ITEMS = 100;

    private final WatchlistItemRepository items;
    private final MarketService market;
    private final UserRepository users;

    public WatchlistServiceImpl(WatchlistItemRepository items, MarketService market, UserRepository users) {
        this.items = items;
        this.market = market;
        this.users = users;
    }

    @Transactional(readOnly = true)
    public List<String> list(UUID userId) {
        return items.findByUser_IdOrderBySortOrderAscCreatedAtAsc(userId).stream()
                .map(item -> item.symbol)
                .toList();
    }

    @Transactional
    public List<String> add(UUID userId, String raw) {
        String symbol = market.normalizeSymbol(raw);
        if (market.getTicker(symbol) == null) {
            throw Errors.validation("Unknown market " + raw);
        }
        long count = items.countByUser_Id(userId);
        if (count >= MAX_ITEMS) {
            throw Errors.validation("Watchlist is limited to " + MAX_ITEMS + " markets");
        }
        if (items.findByUser_IdAndSymbol(userId, symbol).isEmpty()) {
            WatchlistItem item = new WatchlistItem();
            item.user = users.getReferenceById(userId);
            item.symbol = symbol;
            item.sortOrder = (int) count;
            item.createdAt = Instant.now();
            items.save(item);
        }
        return list(userId);
    }

    @Transactional
    public List<String> remove(UUID userId, String raw) {
        String symbol = market.normalizeSymbol(raw);
        items.findByUser_IdAndSymbol(userId, symbol).ifPresent(items::delete);
        return list(userId);
    }
}
