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
@Table(name = "staking_positions", indexes = {
        @Index(name = "staking_user_status_idx", columnList = "user_id, status"),
        @Index(name = "staking_status_idx", columnList = "status")
})
public class StakingPosition {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(columnDefinition = "char(36)")
    public UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    public User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "asset_id", nullable = false)
    public Asset asset;

    @Column(nullable = false, precision = 38, scale = 18)
    public BigDecimal amount;

    @Column(nullable = false, precision = 10, scale = 6)
    public BigDecimal apr;

    @Column(nullable = false, precision = 38, scale = 18)
    public BigDecimal accrued = BigDecimal.ZERO;

    @Column(nullable = false, columnDefinition = "datetime(6)")
    public Instant startedAt = Instant.now();

    @Column(nullable = false, columnDefinition = "datetime(6)")
    public Instant lastAccruedAt = Instant.now();

    @Column(nullable = false)
    public String status = "ACTIVE";

    @Column(columnDefinition = "datetime(6)")
    public Instant unstakedAt;
}
