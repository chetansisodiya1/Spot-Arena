package com.papermarket.util;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

public final class Time {
    private static final DateTimeFormatter ISO_MILLIS =
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'").withZone(ZoneOffset.UTC);

    private Time() {
    }

    public static String iso(Instant instant) {
        return instant == null ? null : ISO_MILLIS.format(instant);
    }

    public static String isoDate(LocalDate date) {
        return date == null ? null : date.toString();
    }

    public static double d(BigDecimal value) {
        return value == null ? 0 : value.doubleValue();
    }

    public static Double dn(BigDecimal value) {
        return value == null ? null : value.doubleValue();
    }

    public static BigDecimal bd(double value) {
        return BigDecimal.valueOf(value);
    }
}
