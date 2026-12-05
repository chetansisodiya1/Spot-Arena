package com.papermarket.repository;

import com.papermarket.entity.QuestClaim;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface QuestClaimRepository extends JpaRepository<QuestClaim, UUID> {
    List<QuestClaim> findByUser_IdAndDay(UUID userId, String day);

    Optional<QuestClaim> findByUser_IdAndQuestIdAndDay(UUID userId, String questId, String day);

    void deleteByUser_Id(UUID userId);
}
