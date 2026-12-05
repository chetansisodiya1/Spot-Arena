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
import jakarta.persistence.UniqueConstraint;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "orders",
        indexes = {
                @Index(name = "orders_user_created_idx", columnList = "user_id, created_at"),
                @Index(name = "orders_open_id_idx", columnList = "status, id")
        },
        uniqueConstraints = @UniqueConstraint(name = "orders_idempotency_idx",
                columnNames = {"user_id", "idempotency_key"}))
public class Order {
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

    @Column(nullable = false)
    public String marketType = "SPOT";

    @Column(nullable = false)
    public String side;

    @Column(nullable = false)
    public String direction = "LONG";

    @Column(nullable = false)
    public String type = "MARKET";

    @Column(nullable = false, precision = 38, scale = 18)
    public BigDecimal quantity;

    @Column(precision = 38, scale = 18)
    public BigDecimal limitPrice;

    @Column(precision = 38, scale = 18)
    public BigDecimal triggerPrice;

    @Column(precision = 38, scale = 18)
    public BigDecimal takeProfitPrice;

    @Column(precision = 38, scale = 18)
    public BigDecimal stopLossPrice;

    @Column(precision = 38, scale = 18)
    public BigDecimal stopPrice;

    @Column(precision = 10, scale = 6)
    public BigDecimal trailPercent;

    @Column(precision = 38, scale = 18)
    public BigDecimal trailPrice;

    @Column(columnDefinition = "char(36)")
    public UUID parentOrderId;

    @Column(nullable = false)
    public String timeInForce = "GTC";

    @Column(nullable = false, precision = 8, scale = 2)
    public BigDecimal leverage = BigDecimal.ONE;

    @Column(nullable = false)
    public String marginType = "ISOLATED";

    @Column(nullable = false, precision = 38, scale = 18)
    public BigDecimal collateral = BigDecimal.ZERO;

    @Column(nullable = false)
    public String status = "PENDING";

    @Column(nullable = false, precision = 38, scale = 18)
    public BigDecimal filledQuantity = BigDecimal.ZERO;

    @Column(precision = 38, scale = 18)
    public BigDecimal averageFillPrice;

    @Column(nullable = false, precision = 38, scale = 18)
    public BigDecimal feePaid = BigDecimal.ZERO;

    @Column(nullable = false)
    public String idempotencyKey;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "strategy_tag_id")
    public StrategyTag strategyTag;

    @Column(nullable = false, columnDefinition = "datetime(6)")
    public Instant createdAt = Instant.now();

    @Column(nullable = false, columnDefinition = "datetime(6)")
    public Instant updatedAt = Instant.now();
}
