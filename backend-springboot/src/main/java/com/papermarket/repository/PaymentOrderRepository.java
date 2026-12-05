package com.papermarket.repository;

import com.papermarket.entity.PaymentOrder;

import jakarta.persistence.LockModeType;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PaymentOrderRepository extends JpaRepository<PaymentOrder, UUID> {
    @EntityGraph(attributePaths = {"cryptoAsset"})
    List<PaymentOrder> findByUser_IdOrderByCreatedAtDesc(UUID userId, Pageable pageable);

    Optional<PaymentOrder> findByIdAndUser_Id(UUID id, UUID userId);

    Optional<PaymentOrder> findByUser_IdAndIdempotencyKey(UUID userId, String idempotencyKey);

    @EntityGraph(attributePaths = {"user", "cryptoAsset"})
    Optional<PaymentOrder> findById(UUID id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from PaymentOrder o join fetch o.user join fetch o.cryptoAsset where o.id = :id")
    Optional<PaymentOrder> lockById(@Param("id") UUID id);

    @Transactional
    @Modifying
    @Query("update PaymentOrder o set o.status = 'FAILED' where o.user.id = :userId and o.status = 'PENDING' and o.createdAt < :cutoff")
    int failExpired(@Param("userId") UUID userId, @Param("cutoff") Instant cutoff);

    @Transactional
    @Modifying
    @Query("update PaymentOrder o set o.status = 'FAILED' where o.id = :id and o.status = 'PENDING'")
    int fail(@Param("id") UUID id);

    Optional<PaymentOrder> findByGatewayAndGatewayOrderId(String gateway, String gatewayOrderId);
}
