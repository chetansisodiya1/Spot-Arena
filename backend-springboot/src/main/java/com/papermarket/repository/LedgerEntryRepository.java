package com.papermarket.repository;

import com.papermarket.entity.LedgerEntry;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface LedgerEntryRepository extends JpaRepository<LedgerEntry, UUID> {
    List<LedgerEntry> findByUser_IdOrderByCreatedAtDesc(UUID userId);

    interface FlowRow {
        UUID getUserId();

        String getSymbol();

        BigDecimal getAmount();

        Instant getCreatedAt();
    }

    @Query("select l.user.id as userId, l.asset.symbol as symbol, l.amount as amount, "
            + "l.createdAt as createdAt from LedgerEntry l "
            + "where l.user.id in :userIds and l.type in :types")
    List<FlowRow> findFlows(@Param("userIds") Collection<UUID> userIds,
                            @Param("types") Collection<String> types);

    void deleteByUser_Id(UUID userId);
}
