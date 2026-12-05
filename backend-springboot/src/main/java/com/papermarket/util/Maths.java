package com.papermarket.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Small helpers that mirror decimal.js division/rounding semantics. */
public final class Maths {
    private static final int DIVISION_SCALE = 20;

    private Maths() {
    }

    public static BigDecimal div(BigDecimal a, BigDecimal b) {
        if (b.signum() == 0) {
            return BigDecimal.ZERO;
        }
        return a.divide(b, DIVISION_SCALE, RoundingMode.HALF_UP);
    }

    public static BigDecimal div(BigDecimal a, long b) {
        return div(a, BigDecimal.valueOf(b));
    }

    public static BigDecimal min(BigDecimal a, BigDecimal b) {
        return a.compareTo(b) <= 0 ? a : b;
    }

    public static BigDecimal max(BigDecimal a, BigDecimal b) {
        return a.compareTo(b) >= 0 ? a : b;
    }

    public static BigDecimal scale18(BigDecimal value) {
        return value == null ? null : value.setScale(18, RoundingMode.HALF_UP);
    }

    public static BigDecimal nz(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    public static double d(BigDecimal value) {
        return value == null ? 0d : value.doubleValue();
    }
}
