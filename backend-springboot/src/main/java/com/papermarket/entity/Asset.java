package com.papermarket.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "assets", uniqueConstraints = {
        @UniqueConstraint(name = "assets_symbol_idx", columnNames = "symbol"),
        @UniqueConstraint(name = "assets_binance_symbol_idx", columnNames = "binance_symbol")
})
public class Asset {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(columnDefinition = "char(36)")
    public UUID id;

    @Column(nullable = false)
    public String symbol;

    @Column(nullable = false)
    public String name;

    @Column(nullable = false)
    public String binanceSymbol;

    public String coinGeckoId;

    @Column(nullable = false)
    public int decimals = 8;

    public String iconUrl;

    @Column(nullable = false)
    public String category = "layer1";

    @Column(nullable = false)
    public boolean isActive = true;

    @Column(nullable = false)
    public boolean isTradeable = true;

    @Column(nullable = false, columnDefinition = "datetime(6)")
    public Instant createdAt = Instant.now();
}
