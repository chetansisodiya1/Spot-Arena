package com.spotarena.repository;

import com.spotarena.entity.UserBadge;
import com.spotarena.entity.UserBadgeId;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface UserBadgeRepository extends JpaRepository<UserBadge, UserBadgeId> {
    List<UserBadge> findByUserId(UUID userId);

    void deleteByUserId(UUID userId);
}
