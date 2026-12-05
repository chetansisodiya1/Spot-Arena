package com.papermarket.repository;

import com.papermarket.entity.LeaderboardEntry;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LeaderboardEntryRepository extends JpaRepository<LeaderboardEntry, UUID> {
    List<LeaderboardEntry> findByPeriodOrderByRankAsc(String period);

    @EntityGraph(attributePaths = {"user"})
    List<LeaderboardEntry> findTop50ByPeriodAndSeasonOrderByRankAsc(String period, String season);

    Optional<LeaderboardEntry> findByUser_IdAndPeriodAndSeason(UUID userId, String period, String season);

    void deleteByUser_Id(UUID userId);
}
