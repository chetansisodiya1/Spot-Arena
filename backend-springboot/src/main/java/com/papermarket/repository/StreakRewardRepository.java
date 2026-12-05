package com.papermarket.repository;

import com.papermarket.entity.StreakReward;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface StreakRewardRepository extends JpaRepository<StreakReward, UUID> {
    List<StreakReward> findAllByOrderByDaysRequiredAsc();

    List<StreakReward> findByDaysRequired(int daysRequired);
}
