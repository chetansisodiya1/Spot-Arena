package com.papermarket.repository;

import com.papermarket.entity.Fill;
import com.papermarket.entity.GridOrder;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FillRepository extends JpaRepository<Fill, UUID> {
    @EntityGraph(attributePaths = {"asset"})
    List<Fill> findByUser_IdOrderByCreatedAtDesc(UUID userId, Pageable pageable);

    @EntityGraph(attributePaths = {"asset"})
    List<Fill> findByUser_IdOrderByCreatedAtAsc(UUID userId);

    @EntityGraph(attributePaths = {"position"})
    Optional<Fill> findFirstByOrder_IdOrderByCreatedAtAsc(UUID orderId);

    @EntityGraph(attributePaths = {"order", "order.strategyTag"})
    @Query("select f from Fill f where f.user.id = :userId")
    List<Fill> findForTagStats(@Param("userId") UUID userId);

    @Query("select sum(f.realizedPnl) from Fill f where f.user.id = :userId")
    BigDecimal sumRealizedPnl(@Param("userId") UUID userId);

    @Query("select coalesce(sum(f.realizedPnl), 0) from Fill f where f.order.id in "
            + "(select g.orderId from GridOrder g where g.bot.id = :botId)")
    BigDecimal sumRealizedPnlByBot(@Param("botId") UUID botId);

    long countByUser_Id(UUID userId);

    @Query("select count(f) from Fill f where f.user.id = :userId and f.realizedPnl is not null")
    long countClosedByUser_Id(@Param("userId") UUID userId);

    @Query("select count(f) from Fill f where f.user.id = :userId and f.realizedPnl > 0")
    long countWinsByUser_Id(@Param("userId") UUID userId);

    interface RealizedRow {
        UUID getUserId();

        BigDecimal getRealized();
    }

    @Query("select f.user.id as userId, coalesce(sum(f.realizedPnl), 0) as realized "
            + "from Fill f group by f.user.id")
    List<RealizedRow> sumRealizedByUser();

    interface DailyRow {
        UUID getUserId();

        long getTrades();

        long getWins();

        long getLosses();

        BigDecimal getVolume();

        BigDecimal getFees();
    }

    @Query("select f.user.id as userId, count(f) as trades, "
            + "sum(case when f.realizedPnl > 0 then 1 else 0 end) as wins, "
            + "sum(case when f.realizedPnl < 0 then 1 else 0 end) as losses, "
            + "coalesce(sum(f.notional), 0) as volume, coalesce(sum(f.fee), 0) as fees "
            + "from Fill f where f.createdAt >= :dayStart group by f.user.id")
    List<DailyRow> dailyStatsByUser(@Param("dayStart") java.time.Instant dayStart);

    void deleteByUser_Id(UUID userId);
}
