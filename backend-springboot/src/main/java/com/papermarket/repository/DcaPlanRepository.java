package com.papermarket.repository;

import com.papermarket.entity.DcaPlan;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DcaPlanRepository extends JpaRepository<DcaPlan, UUID> {
    @EntityGraph(attributePaths = {"asset"})
    List<DcaPlan> findByUser_IdOrderByCreatedAtDesc(UUID userId);

    Optional<DcaPlan> findByIdAndUser_Id(UUID id, UUID userId);

    List<DcaPlan> findTop50ByStatusAndNextRunAtLessThanEqualOrderByNextRunAtAsc(String status, Instant now);

    @Query("select p.asset.symbol from DcaPlan p where p.id = :id")
    Optional<String> findSymbolById(@Param("id") UUID id);

    @Query("select p.strategyTag.id from DcaPlan p where p.id = :id")
    Optional<UUID> findTagIdById(@Param("id") UUID id);

    @Query("select p.user.id from DcaPlan p where p.id = :id")
    Optional<UUID> findUserIdById(@Param("id") UUID id);

    @Transactional
    @Modifying
    @Query("update DcaPlan p set p.nextRunAt = :next where p.id = :id and p.status = 'ACTIVE' "
            + "and p.nextRunAt = :current")
    int claim(@Param("id") UUID id, @Param("current") Instant current, @Param("next") Instant next);

    void deleteByUser_Id(UUID userId);
}
