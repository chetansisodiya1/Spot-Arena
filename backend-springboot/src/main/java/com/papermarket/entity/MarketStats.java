package com.papermarket.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "market_stats")
public class MarketStats {
    @Id
    @Column(columnDefinition = "char(36)")
    public UUID assetId;

    @OneToOne(fetch = FetchType.LAZY)
    @MapsId
    @JoinColumn(name = "asset_id")
    public Asset asset;

    @Column(nullable = false, precision = 38, scale = 18)
    public BigDecimal price = BigDecimal.ZERO;

    @Column(nullable = false, precision = 20, scale = 8)
    public BigDecimal change24hPct = BigDecimal.ZERO;

    @Column(nullable = false, precision = 38, scale = 18)
    public BigDecimal high24h = BigDecimal.ZERO;

    @Column(nullable = false, precision = 38, scale = 18)
    public BigDecimal low24h = BigDecimal.ZERO;

    @Column(nullable = false, precision = 38, scale = 18)
    public BigDecimal volume24hQuote = BigDecimal.ZERO;

    @Column(nullable = false, precision = 38, scale = 18)
    public BigDecimal bid = BigDecimal.ZERO;

    @Column(nullable = false, precision = 38, scale = 18)
    public BigDecimal ask = BigDecimal.ZERO;

    @Column(nullable = false)
    public String source = "binance";

    @Column(columnDefinition = "datetime(6)")
    public Instant lastTickAt;

    @Column(nullable = false, columnDefinition = "datetime(6)")
    public Instant updatedAt = Instant.now();
}
