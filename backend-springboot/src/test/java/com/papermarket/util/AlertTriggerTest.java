package com.papermarket.util;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AlertTriggerTest {
    private static BigDecimal d(String value) {
        return new BigDecimal(value);
    }

    @Test
    void comparesAboveAndBelowTargets() {
        assertTrue(AlertTrigger.isHit("ABOVE", d("101"), d("100"), null));
        assertFalse(AlertTrigger.isHit("ABOVE", d("99"), d("100"), null));
        assertTrue(AlertTrigger.isHit("BELOW", d("99"), d("100"), null));
        assertFalse(AlertTrigger.isHit("BELOW", d("101"), d("100"), null));
    }

    @Test
    void percentageChangesMeasureMoveFromReference() {
        assertTrue(AlertTrigger.isHit("PCT_CHANGE", d("105"), d("5"), d("100")));
        assertTrue(AlertTrigger.isHit("PCT_CHANGE", d("95"), d("5"), d("100")));
        assertFalse(AlertTrigger.isHit("PCT_CHANGE", d("104"), d("5"), d("100")));
        assertFalse(AlertTrigger.isHit("PCT_CHANGE", d("60000"), d("5"), d("60000")));
    }

    @Test
    void neverFiresPercentageChangeWithoutReference() {
        assertFalse(AlertTrigger.isHit("PCT_CHANGE", d("105"), d("5"), null));
        assertFalse(AlertTrigger.isHit("PCT_CHANGE", d("105"), d("5"), BigDecimal.ZERO));
    }
}
