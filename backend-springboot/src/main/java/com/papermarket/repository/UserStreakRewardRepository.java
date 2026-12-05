package com.papermarket.repository;

import com.papermarket.entity.UserStreakReward;
import com.papermarket.entity.UserStreakRewardId;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface UserStreakRewardRepository extends JpaRepository<UserStreakReward, UserStreakRewardId> {
    List<UserStreakReward> findByUserId(UUID userId);

    void deleteByUserId(UUID userId);
}
