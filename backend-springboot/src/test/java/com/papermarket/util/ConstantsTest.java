package com.papermarket.util;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConstantsTest {
    @Test
    void everyDailyQuestIsWorthAtLeastFiftyCents() {
        for (Constants.QuestDefinition quest : Constants.DAILY_QUESTS) {
            assertTrue(quest.reward() >= 0.5);
        }
    }

    @Test
    void givesOneHundredPaperDollarsPerRealDollar() {
        assertEquals(100.0, Constants.paperCashFor(1));
        assertEquals(2500.0, Constants.paperCashFor(25));
        assertEquals(10000.0, Constants.paperCashFor(100));
    }

    @Test
    void rejectsTopUpsOutsideOneToHundredDollars() {
        assertNull(Constants.paperCashFor(0));
        assertNull(Constants.paperCashFor(101));
    }

    @Test
    void capsConversionFeesAtThreeDollars() {
        assertEquals(0, Constants.convertFeeUsd(new BigDecimal("100")).compareTo(new BigDecimal("0.5")));
        assertEquals(0, Constants.convertFeeUsd(new BigDecimal("599")).compareTo(new BigDecimal("2.995")));
        assertEquals(0, Constants.convertFeeUsd(new BigDecimal("600")).compareTo(new BigDecimal("3")));
        assertEquals(0, Constants.convertFeeUsd(new BigDecimal("50000")).compareTo(new BigDecimal("3")));
    }
}
