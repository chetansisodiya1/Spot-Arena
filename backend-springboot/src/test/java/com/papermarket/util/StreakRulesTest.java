package com.papermarket.util;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StreakRulesTest {
    private static final LocalDate LAST = LocalDate.parse("2026-11-20");
    private static final StreakRules.State BASE = new StreakRules.State(5, 1, LAST);

    @Test
    void startsAtDayOne() {
        StreakRules.Step step = StreakRules.nextStreak(new StreakRules.State(0, 1, null), LAST);
        assertEquals(1, step.days());
        assertTrue(step.newDay());
        assertEquals(LAST, step.lastActivityDate());
    }

    @Test
    void doesNotAdvanceTwiceOnTheSameDay() {
        StreakRules.Step step = StreakRules.nextStreak(BASE, LAST);
        assertEquals(5, step.days());
        assertEquals(1, step.freezes());
        assertFalse(step.newDay());
    }

    @Test
    void extendsOnTheNextDay() {
        StreakRules.Step step = StreakRules.nextStreak(BASE, LAST.plusDays(1));
        assertEquals(6, step.days());
        assertEquals(1, step.freezes());
        assertTrue(step.newDay());
    }

    @Test
    void freezeCoversExactlyOneMissedDay() {
        StreakRules.Step step = StreakRules.nextStreak(BASE, LAST.plusDays(2));
        assertEquals(6, step.days());
        assertEquals(0, step.freezes());
        assertTrue(step.newDay());

        StreakRules.Step noFreeze = StreakRules.nextStreak(new StreakRules.State(5, 0, LAST), LAST.plusDays(2));
        assertEquals(1, noFreeze.days());
        assertEquals(0, noFreeze.freezes());
    }

    @Test
    void resetsAfterLongerGapEvenWithFreeze() {
        StreakRules.Step step = StreakRules.nextStreak(BASE, LAST.plusDays(30));
        assertEquals(1, step.days());
        assertEquals(1, step.freezes());
        assertTrue(step.newDay());
    }

    @Test
    void countsCalendarDaysBetween() {
        assertEquals(1, StreakRules.daysBetween(LAST, LAST.plusDays(1)));
        assertEquals(2, StreakRules.daysBetween(LAST, LAST.plusDays(2)));
        assertEquals(0, StreakRules.daysBetween(LAST, LAST));
    }
}
