package com.papermarket.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "quest_claims", uniqueConstraints =
        @UniqueConstraint(name = "quest_claims_user_quest_day_idx",
                columnNames = {"user_id", "quest_id", "day"}))
public class QuestClaim {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(columnDefinition = "char(36)")
    public UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    public User user;

    @Column(nullable = false)
    public String questId;

    @Column(nullable = false)
    public String day;

    @Column(nullable = false, precision = 38, scale = 18)
    public BigDecimal reward;

    public String rewardSymbol;

    @Column(precision = 38, scale = 18)
    public BigDecimal rewardQuantity;

    @Column(nullable = false, columnDefinition = "datetime(6)")
    public Instant claimedAt = Instant.now();
}
