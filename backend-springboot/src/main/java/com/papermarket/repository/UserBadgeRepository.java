package com.papermarket.repository;

import com.papermarket.entity.UserBadge;
import com.papermarket.entity.UserBadgeId;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface UserBadgeRepository extends JpaRepository<UserBadge, UserBadgeId> {
    List<UserBadge> findByUserId(UUID userId);

    void deleteByUserId(UUID userId);
}
