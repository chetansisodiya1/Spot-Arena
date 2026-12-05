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
@Table(name = "fills", indexes = @Index(name = "fills_user_created_idx", columnList = "user_id, created_at"))
public class Fill {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(columnDefinition = "char(36)")
    public UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false)
    public Order order;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    public User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "asset_id", nullable = false)
    public Asset asset;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "position_id")
    public Position position;

    @Column(nullable = false)
    public String side;

    @Column(nullable = false)
    public String direction = "LONG";

    @Column(nullable = false, precision = 38, scale = 18)
    public BigDecimal quantity;

    @Column(nullable = false, precision = 38, scale = 18)
    public BigDecimal price;

    @Column(nullable = false, precision = 38, scale = 18)
    public BigDecimal notional;

    @Column(nullable = false, precision = 38, scale = 18)
    public BigDecimal fee;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "fee_asset_id")
    public Asset feeAsset;

    @Column(precision = 38, scale = 18)
    public BigDecimal realizedPnl;

    @Column(nullable = false)
    public boolean isMaker = false;

    @Column(nullable = false, columnDefinition = "datetime(6)")
    public Instant createdAt = Instant.now();
}
