package com.papermarket.repository;

import com.papermarket.entity.CopyRelationship;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CopyRelationshipRepository extends JpaRepository<CopyRelationship, UUID> {
    @EntityGraph(attributePaths = {"leader"})
    List<CopyRelationship> findByFollower_IdOrderByCreatedAtDesc(UUID followerId);

    Optional<CopyRelationship> findByIdAndFollower_Id(UUID id, UUID followerId);

    Optional<CopyRelationship> findByFollower_IdAndLeader_Id(UUID followerId, UUID leaderId);

    void deleteByFollower_IdOrLeader_Id(UUID followerId, UUID leaderId);
}
