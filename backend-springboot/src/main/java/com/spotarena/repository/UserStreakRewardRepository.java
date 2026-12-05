package com.spotarena.repository;

import com.spotarena.entity.UserStreakReward;
import com.spotarena.entity.UserStreakRewardId;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface UserStreakRewardRepository extends JpaRepository<UserStreakReward, UserStreakRewardId> {
    List<UserStreakReward> findByUserId(UUID userId);

    void deleteByUserId(UUID userId);
}
