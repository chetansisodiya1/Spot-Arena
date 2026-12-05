package com.papermarket.repository;

import com.papermarket.entity.Streak;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface StreakRepository extends JpaRepository<Streak, UUID> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Streak s where s.userId = :userId")
    Optional<Streak> lockById(@Param("userId") UUID userId);

    void deleteByUserId(UUID userId);
}
