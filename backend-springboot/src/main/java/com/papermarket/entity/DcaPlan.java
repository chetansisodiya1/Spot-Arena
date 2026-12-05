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

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "dca_plans")
public class DcaPlan {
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

    @Column(nullable = false, precision = 20, scale = 2)
    public BigDecimal fiatAmount;

    @Column(name = "`interval`", nullable = false)
    public String interval;

    public Integer dayOfWeek;

    @Column(nullable = false, columnDefinition = "datetime(6)")
    public Instant nextRunAt;

    @Column(nullable = false)
    public String status = "ACTIVE";

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "strategy_tag_id")
    public StrategyTag strategyTag;

    @Column(nullable = false, columnDefinition = "datetime(6)")
    public Instant createdAt = Instant.now();

    @Column(columnDefinition = "datetime(6)")
    public Instant cancelledAt;
}
