package com.papermarket.util;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FundingMathTest {
    @Test
    void chargesLongsAndPaysShorts() {
        assertEquals(0, FundingMath.amount(new BigDecimal("1"), new BigDecimal("1000"),
                new BigDecimal("0.0001"), "LONG").compareTo(new BigDecimal("-0.1")));
        assertEquals(0, FundingMath.amount(new BigDecimal("1"), new BigDecimal("1000"),
                new BigDecimal("0.0001"), "SHORT").compareTo(new BigDecimal("0.1")));
    }
}
