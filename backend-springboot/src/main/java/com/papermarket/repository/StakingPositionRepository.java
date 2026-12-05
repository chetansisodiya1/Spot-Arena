package com.papermarket.repository;

import com.papermarket.entity.StakingPosition;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StakingPositionRepository extends JpaRepository<StakingPosition, UUID> {
    List<StakingPosition> findByUser_IdAndStatus(UUID userId, String status);

    List<StakingPosition> findByStatus(String status);

    Optional<StakingPosition> findByIdAndUser_Id(UUID id, UUID userId);

    @EntityGraph(attributePaths = {"asset"})
    List<StakingPosition> findByUser_IdOrderByStartedAtDesc(UUID userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from StakingPosition s where s.id = :id and s.user.id = :userId and s.status = 'ACTIVE'")
    Optional<StakingPosition> lockActive(@Param("id") UUID id, @Param("userId") UUID userId);

    @Query("select s.asset.symbol from StakingPosition s where s.id = :id")
    Optional<String> findSymbolById(@Param("id") UUID id);

    @org.springframework.transaction.annotation.Transactional
    @Modifying
    @Query(value = "update staking_positions set accrued = accrued + amount * apr "
            + "* timestampdiff(microsecond, last_accrued_at, now(6)) / 31536000000000, "
            + "last_accrued_at = now(6) where status = 'ACTIVE' and last_accrued_at < now(6)",
            nativeQuery = true)
    int accrue();

    void deleteByUser_Id(UUID userId);
}
