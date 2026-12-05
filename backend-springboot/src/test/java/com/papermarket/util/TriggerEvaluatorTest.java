package com.papermarket.util;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TriggerEvaluatorTest {
    private static BigDecimal d(String value) {
        return new BigDecimal(value);
    }

    @Test
    void fillsBuyLimitAtOrBelowTheLimit() {
        TriggerEvaluator.Result result = TriggerEvaluator.evaluate(
                new TriggerEvaluator.Input("LIMIT", "BUY", d("99"), d("100"), null, null, null));
        assertTrue(result.triggered());
        assertEquals(0, result.executionPrice().compareTo(d("99")));
    }

    @Test
    void doesNotFillSellLimitAboveTheMarket() {
        TriggerEvaluator.Result result = TriggerEvaluator.evaluate(
                new TriggerEvaluator.Input("LIMIT", "SELL", d("99"), d("100"), null, null, null));
        assertFalse(result.triggered());
    }

    @Test
    void triggersStopLossSellBelowStop() {
        TriggerEvaluator.Result result = TriggerEvaluator.evaluate(
                new TriggerEvaluator.Input("STOP_LOSS", "SELL", d("95"), null, d("98"), null, null));
        assertTrue(result.triggered());
    }

    @Test
    void stopLimitUsesLimitPrice() {
        TriggerEvaluator.Result result = TriggerEvaluator.evaluate(
                new TriggerEvaluator.Input("STOP_LIMIT", "SELL", d("95"), d("97"), d("98"), null, null));
        assertTrue(result.triggered());
        assertEquals(0, result.executionPrice().compareTo(d("97")));
    }

    @Test
    void trailingStopRatchetsUpForSellOrders() {
        TriggerEvaluator.Result first = TriggerEvaluator.evaluate(
                new TriggerEvaluator.Input("TRAILING_STOP", "SELL", d("100"), null, null, null, d("5")));
        assertEquals(0, first.nextTrailPrice().compareTo(d("95")));

        TriggerEvaluator.Result second = TriggerEvaluator.evaluate(
                new TriggerEvaluator.Input("TRAILING_STOP", "SELL", d("110"), null, null, first.nextTrailPrice(), d("5")));
        assertEquals(0, second.nextTrailPrice().compareTo(d("104.5")));
        assertFalse(second.triggered());
    }

    @Test
    void unknownOrderTypesDoNotTrigger() {
        TriggerEvaluator.Result result = TriggerEvaluator.evaluate(
                new TriggerEvaluator.Input("MARKET", "BUY", d("100"), null, null, null, null));
        assertFalse(result.triggered());
        assertNull(result.nextTrailPrice());
    }
}
