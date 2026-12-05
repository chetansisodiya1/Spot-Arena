package com.papermarket.repository;

import com.papermarket.entity.Position;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PositionRepository extends JpaRepository<Position, UUID> {
    List<Position> findByUser_IdAndStatusOrderByOpenedAtDesc(UUID userId, String status);

    @EntityGraph(attributePaths = {"asset", "strategyTag"})
    List<Position> findByUser_IdAndStatus(UUID userId, String status);

    Optional<Position> findByUser_IdAndAsset_IdAndMarketTypeAndStatusAndDirection(
            UUID userId, UUID assetId, String marketType, String status, String direction);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Position p where p.user.id = :userId and p.asset.id = :assetId "
            + "and p.marketType = :marketType and p.status = :status and p.direction = :direction")
    Optional<Position> lockOpen(@Param("userId") UUID userId,
                                @Param("assetId") UUID assetId,
                                @Param("marketType") String marketType,
                                @Param("status") String status,
                                @Param("direction") String direction);

    @EntityGraph(attributePaths = {"asset", "user", "strategyTag"})
    List<Position> findByStatusOrderByIdAsc(String status);

    @EntityGraph(attributePaths = {"asset"})
    @Query("select p from Position p where p.id = :id")
    Optional<Position> findWithAssetById(@Param("id") UUID id);

    @Query("select p.asset.symbol from Position p where p.id = :id")
    Optional<String> findSymbolById(@Param("id") UUID id);

    interface OpenPositionRow {
        UUID getUserId();

        String getSymbol();

        BigDecimal getQuantity();

        BigDecimal getAverageEntryPrice();

        String getDirection();

        String getMarketType();
    }

    @Query("select p.user.id as userId, p.asset.symbol as symbol, p.quantity as quantity, "
            + "p.averageEntryPrice as averageEntryPrice, p.direction as direction, "
            + "p.marketType as marketType from Position p where p.status = 'OPEN'")
    List<OpenPositionRow> findOpenPositionRows();

    interface FundingRow {
        UUID getId();

        UUID getUserId();

        String getSymbol();
    }

    @Query("select p.id from Position p where p.status = 'OPEN' and p.marketType = 'PERP' "
            + "and (p.lastFundingAt is null or p.lastFundingAt <= :cutoff)")
    List<UUID> findDuePerpIds(@Param("cutoff") Instant cutoff);

    @Query("select p.id from Position p where p.user.id = :userId and p.status = 'OPEN' "
            + "and p.marketType = 'PERP'")
    List<UUID> findOpenPerpIdsByUser(@Param("userId") UUID userId);

    @Query("select p.user.id from Position p where p.id = :id")
    Optional<UUID> findUserIdById(@Param("id") UUID id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Position p where p.id = :id and p.status = 'OPEN'")
    Optional<Position> lockOpenById(@Param("id") UUID id);

    List<Position> findByStatus(String status);

    List<Position> findByUser_IdOrderByOpenedAtDesc(UUID userId);

    void deleteByUser_Id(UUID userId);
}
