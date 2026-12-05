package com.papermarket.repository;

import com.papermarket.entity.Order;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OrderRepository extends JpaRepository<Order, UUID> {
    Optional<Order> findByUser_IdAndIdempotencyKey(UUID userId, String idempotencyKey);

    Optional<Order> findByIdAndUser_Id(UUID id, UUID userId);

    @EntityGraph(attributePaths = {"user"})
    @Query("select o from Order o where o.id = :id")
    Optional<Order> findWithUserById(@Param("id") UUID id);

    List<Order> findByUser_IdOrderByCreatedAtDesc(UUID userId, Pageable pageable);

    List<Order> findByUser_IdAndStatusOrderByCreatedAtDesc(UUID userId, String status);

    @EntityGraph(attributePaths = {"asset"})
    List<Order> findByUser_IdAndStatusOrderByCreatedAtDesc(UUID userId, String status, Pageable pageable);

    List<Order> findByUser_IdAndStatusIn(UUID userId, List<String> statuses);

    @EntityGraph(attributePaths = {"asset", "user", "strategyTag"})
    List<Order> findByStatusOrderByIdAsc(String status);

    List<Order> findByParentOrderIdAndStatus(UUID parentOrderId, String status);

    List<Order> findByStatusInOrderByIdAsc(List<String> statuses);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from Order o where o.id = :id")
    Optional<Order> lockById(@Param("id") UUID id);

    @Query("select o from Order o where o.status in :statuses and o.id > :cursor order by o.id asc")
    List<Order> findOpenAfterCursor(@Param("statuses") List<String> statuses,
                                    @Param("cursor") UUID cursor,
                                    Pageable pageable);

    long countByUser_Id(UUID userId);

    interface QuestMetricsRow {
        long getTrades();

        long getCoins();

        java.math.BigDecimal getVolume();

        long getConverts();
    }

    @Query("""
            select count(case when o.idempotencyKey not like 'convert-%' then 1 else null end) as trades,
                   count(distinct case when o.idempotencyKey not like 'convert-%' then o.asset.id else null end) as coins,
                   coalesce(sum(case when o.idempotencyKey not like 'convert-%' then o.filledQuantity * o.averageFillPrice else 0 end), 0) as volume,
                   count(distinct case when o.idempotencyKey like 'convert-%' then function('regexp_replace', o.idempotencyKey, '-(buy|sell)$', '') else null end) as converts
            from Order o
            where o.user.id = :userId and o.status = 'FILLED' and o.updatedAt >= :dayStart
            """)
    QuestMetricsRow questMetrics(@Param("userId") UUID userId, @Param("dayStart") java.time.Instant dayStart);

    void deleteByUser_Id(UUID userId);
}
