package com.papermarket.repository;

import com.papermarket.entity.ActivityFeed;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ActivityFeedRepository extends JpaRepository<ActivityFeed, UUID> {
    @EntityGraph(attributePaths = {"user"})
    List<ActivityFeed> findByVisibilityOrderByCreatedAtDesc(String visibility, Pageable pageable);

    void deleteByUser_Id(UUID userId);
}
