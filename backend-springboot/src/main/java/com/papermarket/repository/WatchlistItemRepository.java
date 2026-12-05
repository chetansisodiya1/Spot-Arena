package com.papermarket.repository;

import com.papermarket.entity.WatchlistItem;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WatchlistItemRepository extends JpaRepository<WatchlistItem, UUID> {
    List<WatchlistItem> findByUser_IdOrderBySortOrderAscCreatedAtAsc(UUID userId);

    Optional<WatchlistItem> findByUser_IdAndSymbol(UUID userId, String symbol);

    long countByUser_Id(UUID userId);

    void deleteByUser_Id(UUID userId);
}
