package com.papermarket.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "user_settings")
public class UserSettings {
    @Id
    @Column(columnDefinition = "char(36)")
    public UUID userId;

    @Column(nullable = false)
    public String baseCurrency = "USD";

    @Column(nullable = false)
    public String feeTier = "standard";

    @Column(nullable = false, precision = 8, scale = 2)
    public BigDecimal defaultLeverage = BigDecimal.ONE;

    @Column(nullable = false)
    public String theme = "dark";

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false)
    public Map<String, Object> notificationPrefs = new HashMap<>();

    @Column(nullable = false)
    public String streakTimezone = "UTC";
}
