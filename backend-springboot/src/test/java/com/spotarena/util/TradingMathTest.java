package com.spotarena.util;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TradingMathTest {
    private static BigDecimal d(String value) {
        return new BigDecimal(value);
    }

    @Test
    void computesNotionalAndFee() {
        BigDecimal value = TradingMath.notional(d("0.1"), d("64000"));
        assertEquals(0, value.compareTo(d("6400")));
        assertEquals(0, TradingMath.feeFor(value).compareTo(BigDecimal.ZERO));
    }

    @Test
    void computesUnrealizedAndRealizedPnl() {
        assertEquals(0, TradingMath.unrealizedPnl(d("64000"), d("65000"), d("0.1"), "LONG").compareTo(d("100")));
        assertEquals(0, TradingMath.unrealizedPnl(d("65000"), d("64000"), d("0.1"), "SHORT").compareTo(d("100")));
        assertEquals(0, TradingMath.realizePnl(d("65000"), d("64000"), d("0.1"), "LONG").compareTo(d("-100")));
    }

    @Test
    void computesLiquidationPrices() {
        assertEquals(0, TradingMath.liquidationPrice(d("60000"), d("10"), "LONG").compareTo(d("54300")));
        assertEquals(0, TradingMath.liquidationPrice(d("60000"), d("10"), "SHORT").compareTo(d("65700")));
        assertEquals(0, TradingMath.liquidationPrice(d("60000"), d("1"), "LONG").compareTo(BigDecimal.ZERO));
    }

    @Test
    void computesWeightedAverageEntry() {
        assertEquals(0, TradingMath.weightedAverage(d("1"), d("60000"), d("1"), d("70000"))
                .compareTo(d("65000")));
    }

    @Test
    void allowsOnlyTinyRoundingOvershootsInBalances() {
        assertTrue(TradingMath.withinBalance(d("188"), d("187.999999999999998953")));
        assertTrue(TradingMath.withinBalance(d("0.12345678901234568"), d("0.123456789012345678")));
        assertTrue(TradingMath.withinBalance(d("1"), d("1")));
        assertFalse(TradingMath.withinBalance(d("1.01"), d("1")));
        assertFalse(TradingMath.withinBalance(d("0.000000000001"), BigDecimal.ZERO));
        assertTrue(TradingMath.withinBalance(d("0.5"), d("1")));
    }

    @Test
    void capsSlippageAndMakesBuysAndSellsWorse() {
        assertEquals(0, TradingMath.slippageBps(d("100000")).compareTo(d("50")));
        assertEquals(0, TradingMath.slippageBps(d("1000")).compareTo(d("10")));
        assertTrue(TradingMath.executionPrice(d("1000"), "buy", d("1000")).compareTo(d("1000")) > 0);
        assertTrue(TradingMath.executionPrice(d("1000"), "sell", d("1000")).compareTo(d("1000")) < 0);
    }

    @Test
    void splitsLargeOrdersAndPreservesAveragePrice() {
        List<TradingMath.SimulatedFill> fills = TradingMath.simulateFills(d("1000"), "buy", d("3"), d("3000"));
        assertEquals(5, fills.size());
        BigDecimal totalQty = fills.stream().map(TradingMath.SimulatedFill::quantity)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        assertEquals(0, totalQty.compareTo(d("3")));
        BigDecimal average = fills.stream()
                .map(fill -> fill.price().multiply(fill.quantity()))
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(totalQty, 18, RoundingMode.HALF_UP);
        assertEquals(TradingMath.executionPrice(d("1000"), "buy", d("3000")).setScale(10, RoundingMode.HALF_UP),
                average.setScale(10, RoundingMode.HALF_UP));
    }

    @Test
    void keepsSmallOrdersAsOneFill() {
        assertEquals(1, TradingMath.simulateFills(d("1000"), "sell", d("0.1"), d("100")).size());
    }
}
