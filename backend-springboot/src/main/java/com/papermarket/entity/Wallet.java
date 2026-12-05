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
import jakarta.persistence.UniqueConstraint;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "wallets", uniqueConstraints =
        @UniqueConstraint(name = "wallets_user_asset_type_idx", columnNames = {"user_id", "asset_id", "type"}))
public class Wallet {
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
    public String type = "SPOT";

    @Column(nullable = false, precision = 38, scale = 18)
    public BigDecimal balance = BigDecimal.ZERO;

    @Column(nullable = false, precision = 38, scale = 18)
    public BigDecimal lockedBalance = BigDecimal.ZERO;

    @Column(nullable = false, columnDefinition = "datetime(6)")
    public Instant createdAt = Instant.now();

    @Column(nullable = false, columnDefinition = "datetime(6)")
    public Instant updatedAt = Instant.now();
}
