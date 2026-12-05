package com.papermarket.util;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class GridMathTest {
    private static final List<BigDecimal> LEVELS = GridMath.levels(
            new BigDecimal("100"), new BigDecimal("140"), 5);

    @Test
    void buildsEvenlySpacedLevels() {
        assertEquals(List.of("100", "110", "120", "130", "140"),
                LEVELS.stream().map(BigDecimal::toPlainString).toList());
    }

    @Test
    void rejectsInvalidRanges() {
        assertEquals(List.of(), GridMath.levels(new BigDecimal("140"), new BigDecimal("100"), 5));
        assertEquals(List.of(), GridMath.levels(new BigDecimal("100"), new BigDecimal("140"), 1));
    }

    @Test
    void counterOrderSitsOneLevelAway() {
        GridMath.CounterOrder sell = GridMath.counterOrder("buy", 1, LEVELS);
        assertEquals("sell", sell.side());
        assertEquals(2, sell.level());
        assertEquals(0, sell.price().compareTo(new BigDecimal("120")));

        GridMath.CounterOrder buy = GridMath.counterOrder("sell", 2, LEVELS);
        assertEquals("buy", buy.side());
        assertEquals(1, buy.level());
        assertEquals(0, buy.price().compareTo(new BigDecimal("110")));
    }

    @Test
    void counterOrderStopsAtEdges() {
        assertNull(GridMath.counterOrder("buy", 4, LEVELS));
        assertNull(GridMath.counterOrder("sell", 0, LEVELS));
    }
}
