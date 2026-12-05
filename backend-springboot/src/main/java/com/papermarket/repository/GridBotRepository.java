package com.papermarket.repository;

import com.papermarket.entity.GridBot;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface GridBotRepository extends JpaRepository<GridBot, UUID> {
    @EntityGraph(attributePaths = {"asset"})
    List<GridBot> findByUser_IdOrderByCreatedAtDesc(UUID userId);

    @EntityGraph(attributePaths = {"asset", "user"})
    List<GridBot> findByStatus(String status);

    Optional<GridBot> findByIdAndUser_Id(UUID id, UUID userId);

    void deleteByUser_Id(UUID userId);
}
