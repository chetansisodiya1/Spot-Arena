package com.papermarket.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "daily_stats")
@IdClass(DailyStatId.class)
public class DailyStat {
    @Id
    @Column(columnDefinition = "char(36)")
    public UUID userId;

    @Id
    @Column(columnDefinition = "date")
    public LocalDate date;

    @Column(nullable = false, precision = 38, scale = 18)
    public BigDecimal startingEquity;

    @Column(nullable = false, precision = 38, scale = 18)
    public BigDecimal endingEquity;

    @Column(nullable = false, precision = 38, scale = 18)
    public BigDecimal dailyPnl;

    @Column(nullable = false)
    public int tradesCount = 0;

    @Column(nullable = false)
    public int wins = 0;

    @Column(nullable = false)
    public int losses = 0;

    @Column(nullable = false, precision = 38, scale = 18)
    public BigDecimal feesPaid = BigDecimal.ZERO;

    @Column(nullable = false, precision = 38, scale = 18)
    public BigDecimal volume = BigDecimal.ZERO;
}
