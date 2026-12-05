package com.papermarket.repository;

import com.papermarket.entity.MarketStats;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface MarketStatsRepository extends JpaRepository<MarketStats, UUID> {
}
