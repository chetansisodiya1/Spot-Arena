package com.papermarket.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "streaks")
public class Streak {
    @Id
    @Column(columnDefinition = "char(36)")
    public UUID userId;

    @Column(nullable = false)
    public int currentDays = 0;

    @Column(nullable = false)
    public int longestDays = 0;

    @Column(columnDefinition = "date")
    public LocalDate lastActivityDate;

    @Column(columnDefinition = "datetime(6)")
    public Instant streakStartedAt;

    @Column(nullable = false)
    public int freezesRemaining = 1;

    @Column(nullable = false)
    public int totalActiveDays = 0;

    @Column(nullable = false)
    public int points = 0;

    @Column(nullable = false, columnDefinition = "datetime(6)")
    public Instant updatedAt = Instant.now();
}
