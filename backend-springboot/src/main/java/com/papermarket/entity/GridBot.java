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
@Table(name = "grid_bots", indexes = @Index(name = "grid_user_status_idx", columnList = "user_id, status"))
public class GridBot {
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
    public BigDecimal lowerPrice;

    @Column(nullable = false, precision = 38, scale = 18)
    public BigDecimal upperPrice;

    @Column(nullable = false)
    public int gridCount;

    @Column(nullable = false, precision = 38, scale = 18)
    public BigDecimal amountPerGrid;

    @Column(nullable = false)
    public String status = "ACTIVE";

    @Column(nullable = false, precision = 38, scale = 18)
    public BigDecimal realizedPnl = BigDecimal.ZERO;

    @Column(nullable = false, columnDefinition = "datetime(6)")
    public Instant createdAt = Instant.now();

    @Column(columnDefinition = "datetime(6)")
    public Instant stoppedAt;
}
