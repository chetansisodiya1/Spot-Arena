package com.papermarket.repository;

import com.papermarket.entity.PriceAlert;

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

public interface PriceAlertRepository extends JpaRepository<PriceAlert, UUID> {
    @EntityGraph(attributePaths = {"asset"})
    List<PriceAlert> findByUser_IdOrderByCreatedAtDesc(UUID userId);

    @EntityGraph(attributePaths = {"asset", "user"})
    List<PriceAlert> findByStatusOrderByIdAsc(String status);

    @Transactional
    @Modifying
    @Query("update PriceAlert a set a.status = 'TRIGGERED', a.triggeredAt = :now "
            + "where a.id = :id and a.status = 'ACTIVE'")
    int trigger(@Param("id") UUID id, @Param("now") Instant now);

    @Transactional
    @Modifying
    @Query("update PriceAlert a set a.referencePrice = :price "
            + "where a.id = :id and a.referencePrice is null")
    int setReferenceIfMissing(@Param("id") UUID id, @Param("price") java.math.BigDecimal price);

    Optional<PriceAlert> findByIdAndUser_Id(UUID id, UUID userId);

    void deleteByUser_Id(UUID userId);
}
