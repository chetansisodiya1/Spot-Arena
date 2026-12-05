package com.papermarket.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "leaderboard_entries", indexes =
        @Index(name = "leaderboard_period_rank_idx", columnList = "period, `rank`"))
public class LeaderboardEntry {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(columnDefinition = "char(36)")
    public UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    public User user;

    @Column(nullable = false)
    public String period;

    @Column(nullable = false)
    public String season = "ALLTIME";

    @Column(name = "`rank`", nullable = false)
    public int rank;

    @Column(nullable = false, precision = 38, scale = 18)
    public BigDecimal equity;

    @Column(nullable = false, precision = 20, scale = 8)
    public BigDecimal pnlPct;

    @Column(nullable = false, columnDefinition = "datetime(6)")
    public Instant updatedAt = Instant.now();
}
