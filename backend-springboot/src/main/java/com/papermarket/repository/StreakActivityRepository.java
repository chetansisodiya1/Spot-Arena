package com.papermarket.repository;

import com.papermarket.entity.StreakActivity;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StreakActivityRepository extends JpaRepository<StreakActivity, UUID> {
    Optional<StreakActivity> findByUser_IdAndDateAndActivityType(UUID userId, LocalDate date, String type);

    List<StreakActivity> findByUser_IdAndDate(UUID userId, LocalDate date);

    void deleteByUser_Id(UUID userId);
}
