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
@Table(name = "price_alerts", indexes = {
        @Index(name = "alerts_user_status_idx", columnList = "user_id, status"),
        @Index(name = "alerts_active_idx", columnList = "status, id")
})
public class PriceAlert {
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

    @Column(name = "`condition`", nullable = false)
    public String condition;

    @Column(nullable = false, precision = 38, scale = 18)
    public BigDecimal targetValue;

    @Column(precision = 38, scale = 18)
    public BigDecimal referencePrice;

    @Column(nullable = false)
    public String status = "ACTIVE";

    @Column(nullable = false, columnDefinition = "datetime(6)")
    public Instant createdAt = Instant.now();

    @Column(columnDefinition = "datetime(6)")
    public Instant triggeredAt;
}
