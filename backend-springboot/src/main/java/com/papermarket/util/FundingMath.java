package com.papermarket.util;

import java.math.BigDecimal;

public final class FundingMath {
    private FundingMath() {
    }

    /** Longs pay funding, shorts receive it. */
    public static BigDecimal amount(BigDecimal quantity, BigDecimal mark, BigDecimal rate, String direction) {
        BigDecimal value = quantity.multiply(mark).multiply(rate);
        return "LONG".equals(direction) ? value.negate() : value;
    }
}
