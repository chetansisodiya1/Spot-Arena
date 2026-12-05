package com.papermarket.repository;

import com.papermarket.entity.DcaRun;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface DcaRunRepository extends JpaRepository<DcaRun, UUID> {
    @EntityGraph(attributePaths = {"plan", "plan.asset"})
    List<DcaRun> findByUser_IdOrderByExecutedAtDesc(UUID userId, Pageable pageable);

    void deleteByUser_Id(UUID userId);
}
