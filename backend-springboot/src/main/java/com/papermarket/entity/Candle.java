package com.papermarket.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "candles")
@IdClass(CandleId.class)
public class Candle {
    @Id
    @Column(columnDefinition = "char(36)")
    public UUID assetId;

    @Id
    @Column(name = "`interval`")
    public String interval;

    @Id
    @Column(columnDefinition = "datetime(6)")
    public Instant openTime;

    @Column(nullable = false, precision = 38, scale = 18)
    public BigDecimal open;

    @Column(nullable = false, precision = 38, scale = 18)
    public BigDecimal high;

    @Column(nullable = false, precision = 38, scale = 18)
    public BigDecimal low;

    @Column(nullable = false, precision = 38, scale = 18)
    public BigDecimal close;

    @Column(nullable = false, precision = 38, scale = 18)
    public BigDecimal volume;

    @Column(nullable = false)
    public String source = "binance";
}
