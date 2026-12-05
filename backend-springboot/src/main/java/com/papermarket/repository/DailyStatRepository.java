package com.papermarket.repository;

import com.papermarket.entity.DailyStat;
import com.papermarket.entity.DailyStatId;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DailyStatRepository extends JpaRepository<DailyStat, DailyStatId> {
    List<DailyStat> findByUserIdOrderByDateAsc(UUID userId);

    Optional<DailyStat> findByUserIdAndDate(UUID userId, LocalDate date);

    List<DailyStat> findByUserIdAndDateGreaterThanEqualOrderByDateAsc(UUID userId, LocalDate from);

    void deleteByUserId(UUID userId);
}
