package com.papermarket.util;

import com.papermarket.dto.Views;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AnalyticsMathTest {
    private static BigDecimal d(String value) {
        return new BigDecimal(value);
    }

    @Test
    void computesDrawdownWinRateProfitFactorAndExposure() {
        Views.PerformanceView result = AnalyticsMath.performance(
                List.of(new AnalyticsMath.EquityPoint(d("100")), new AnalyticsMath.EquityPoint(d("120")),
                        new AnalyticsMath.EquityPoint(d("90")), new AnalyticsMath.EquityPoint(d("130"))),
                List.of(d("10"), d("-5"), d("20")),
                10, 20);

        assertEquals(30.0, result.totalReturn(), 0.0001);
        assertEquals(25.0, result.maxDrawdown(), 0.0001);
        assertEquals(66.67, result.winRate(), 0.0001);
        assertEquals(6.0, result.profitFactor(), 0.0001);
        assertEquals(50.0, result.exposurePct(), 0.0001);
    }

    @Test
    void computesTaxLotsFifoAndLifo() {
        List<AnalyticsMath.FillLike> fills = List.of(
                new AnalyticsMath.FillLike("BTC", "BUY", d("1"), d("100"), BigDecimal.ZERO, Instant.parse("2026-01-01T00:00:00Z")),
                new AnalyticsMath.FillLike("BTC", "BUY", d("1"), d("200"), BigDecimal.ZERO, Instant.parse("2026-02-01T00:00:00Z")),
                new AnalyticsMath.FillLike("BTC", "SELL", d("1"), d("300"), BigDecimal.ZERO, Instant.parse("2026-03-01T00:00:00Z")));

        List<Views.TaxLotView> fifo = AnalyticsMath.taxLots(fills, null);
        assertEquals(1, fifo.size());
        assertEquals(200.0, fifo.get(0).gain(), 0.0001);

        List<Views.TaxLotView> lifo = AnalyticsMath.taxLots(fills, "LIFO");
        assertEquals(1, lifo.size());
        assertEquals(100.0, lifo.get(0).gain(), 0.0001);
    }
}
