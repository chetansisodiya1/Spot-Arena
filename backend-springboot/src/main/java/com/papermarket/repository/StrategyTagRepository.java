package com.papermarket.repository;

import com.papermarket.entity.StrategyTag;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StrategyTagRepository extends JpaRepository<StrategyTag, UUID> {
    List<StrategyTag> findByUser_IdOrderByCreatedAtAsc(UUID userId);

    Optional<StrategyTag> findByIdAndUser_Id(UUID id, UUID userId);

    Optional<StrategyTag> findByUser_IdAndName(UUID userId, String name);

    void deleteByUser_Id(UUID userId);
}
