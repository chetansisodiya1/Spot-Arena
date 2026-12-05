package com.papermarket.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "user_streak_rewards")
@IdClass(UserStreakRewardId.class)
public class UserStreakReward {
    @Id
    @Column(columnDefinition = "char(36)")
    public UUID userId;

    @Id
    @Column(columnDefinition = "char(36)")
    public UUID rewardId;

    @Column(nullable = false, columnDefinition = "datetime(6)")
    public Instant claimedAt = Instant.now();
}
