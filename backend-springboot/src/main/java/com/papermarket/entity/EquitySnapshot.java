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
@Table(name = "equity_snapshots", indexes =
        @Index(name = "equity_user_time_idx", columnList = "user_id, captured_at"))
public class EquitySnapshot {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(columnDefinition = "char(36)")
    public UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    public User user;

    @Column(nullable = false, precision = 38, scale = 18)
    public BigDecimal totalEquity;

    @Column(nullable = false, precision = 38, scale = 18)
    public BigDecimal cash;

    @Column(nullable = false, precision = 38, scale = 18)
    public BigDecimal holdingsValue;

    @Column(nullable = false, precision = 38, scale = 18)
    public BigDecimal unrealizedPnl;

    @Column(nullable = false, precision = 38, scale = 18)
    public BigDecimal realizedPnl;

    @Column(nullable = false, precision = 38, scale = 18)
    public BigDecimal marginLocked = BigDecimal.ZERO;

    @Column(nullable = false, columnDefinition = "datetime(6)")
    public Instant capturedAt = Instant.now();
}
