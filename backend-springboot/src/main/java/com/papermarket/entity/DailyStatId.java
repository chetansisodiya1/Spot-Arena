package com.papermarket.entity;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

public class DailyStatId implements Serializable {
    public UUID userId;
    public LocalDate date;

    public DailyStatId() {
    }

    public DailyStatId(UUID userId, LocalDate date) {
        this.userId = userId;
        this.date = date;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof DailyStatId that)) return false;
        return Objects.equals(userId, that.userId) && Objects.equals(date, that.date);
    }

    @Override
    public int hashCode() {
        return Objects.hash(userId, date);
    }
}
