package com.papermarket.util;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;

public final class StreakRules {
    private StreakRules() {
    }

    public static LocalDate today() {
        return LocalDate.now(ZoneOffset.UTC);
    }

    public static long daysBetween(LocalDate from, LocalDate to) {
        return ChronoUnit.DAYS.between(from, to);
    }

    public record State(int days, int freezes, LocalDate lastActivityDate) {
    }

    public record Step(int days, int freezes, LocalDate lastActivityDate, boolean newDay) {
    }

    public static Step nextStreak(State state, LocalDate date) {
        if (state.lastActivityDate() == null) {
            return new Step(1, state.freezes(), date, true);
        }
        long gap = daysBetween(state.lastActivityDate(), date);
        if (gap <= 0) {
            return new Step(state.days(), state.freezes(), state.lastActivityDate(), false);
        }
        if (gap == 1) {
            return new Step(state.days() + 1, state.freezes(), date, true);
        }
        if (gap == 2 && state.freezes() > 0) {
            return new Step(state.days() + 1, state.freezes() - 1, date, true);
        }
        return new Step(1, state.freezes(), date, true);
    }
}
