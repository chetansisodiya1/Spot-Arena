package com.papermarket.repository;

import com.papermarket.entity.Liquidation;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface LiquidationRepository extends JpaRepository<Liquidation, UUID> {
    void deleteByUser_Id(UUID userId);
}
