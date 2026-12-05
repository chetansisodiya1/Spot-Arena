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
@Table(name = "grid_orders", indexes = @Index(name = "grid_bot_status_idx", columnList = "bot_id, status"))
public class GridOrder {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(columnDefinition = "char(36)")
    public UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "bot_id", nullable = false)
    public GridBot bot;

    @Column(nullable = false, columnDefinition = "char(36)")
    public UUID orderId;

    @Column(nullable = false)
    public int level;

    @Column(nullable = false)
    public String side;

    @Column(nullable = false, precision = 38, scale = 18)
    public BigDecimal price;

    @Column(nullable = false)
    public String status = "OPEN";

    @Column(nullable = false, columnDefinition = "datetime(6)")
    public Instant createdAt = Instant.now();
}
