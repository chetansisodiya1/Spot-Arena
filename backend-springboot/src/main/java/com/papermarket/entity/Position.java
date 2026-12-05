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
@Table(name = "positions", indexes = {
        @Index(name = "positions_user_status_idx", columnList = "user_id, status"),
        @Index(name = "positions_open_id_idx", columnList = "status, id")
})
public class Position {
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
    public String direction = "LONG";

    @Column(nullable = false)
    public String status = "OPEN";

    @Column(nullable = false, precision = 38, scale = 18)
    public BigDecimal quantity;

    @Column(nullable = false, precision = 38, scale = 18)
    public BigDecimal averageEntryPrice;

    @Column(nullable = false, precision = 38, scale = 18)
    public BigDecimal collateral = BigDecimal.ZERO;

    @Column(nullable = false, precision = 8, scale = 2)
    public BigDecimal leverage = BigDecimal.ONE;

    @Column(precision = 38, scale = 18)
    public BigDecimal liquidationPrice;

    @Column(precision = 38, scale = 18)
    public BigDecimal takeProfitPrice;

    @Column(precision = 38, scale = 18)
    public BigDecimal stopLossPrice;

    @Column(nullable = false, precision = 20, scale = 10)
    public BigDecimal fundingRate = BigDecimal.ZERO;

    @Column(columnDefinition = "datetime(6)")
    public Instant lastFundingAt;

    @Column(nullable = false)
    public String marginType = "ISOLATED";

    @Column(nullable = false, columnDefinition = "datetime(6)")
    public Instant openedAt = Instant.now();

    @Column(columnDefinition = "datetime(6)")
    public Instant closedAt;

    @Column(precision = 38, scale = 18)
    public BigDecimal closePrice;

    public String closeReason;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "strategy_tag_id")
    public StrategyTag strategyTag;
}
