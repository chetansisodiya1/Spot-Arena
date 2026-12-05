package com.papermarket.repository;

import com.papermarket.entity.EquitySnapshot;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface EquitySnapshotRepository extends JpaRepository<EquitySnapshot, UUID> {
    List<EquitySnapshot> findByUser_IdOrderByCapturedAtDesc(UUID userId);

    EquitySnapshot findFirstByUser_IdOrderByCapturedAtDesc(UUID userId);

    List<EquitySnapshot> findByUser_IdOrderByCapturedAtAsc(UUID userId);

    interface LatestRow {
        UUID getUserId();

        Instant getCapturedAt();
    }

    @Query("select e.user.id as userId, max(e.capturedAt) as capturedAt from EquitySnapshot e "
            + "group by e.user.id")
    List<LatestRow> findLatestPerUser();

    @EntityGraph(attributePaths = {"user"})
    List<EquitySnapshot> findByCapturedAtGreaterThanEqualOrderByCapturedAtAsc(Instant since);

    void deleteByUser_Id(UUID userId);
}
