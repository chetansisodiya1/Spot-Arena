package com.papermarket.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "streak_rewards", uniqueConstraints =
        @UniqueConstraint(name = "streak_rewards_days_required_idx", columnNames = "days_required"))
public class StreakReward {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(columnDefinition = "char(36)")
    public UUID id;

    @Column(nullable = false)
    public int daysRequired;

    @Column(nullable = false)
    public String rewardType;

    @Column(nullable = false, precision = 20, scale = 2)
    public BigDecimal amount = BigDecimal.ZERO;

    @Column(nullable = false)
    public String description;
}
