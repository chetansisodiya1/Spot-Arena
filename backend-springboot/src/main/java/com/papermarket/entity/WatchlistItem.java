package com.papermarket.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "watchlist_items", uniqueConstraints =
        @UniqueConstraint(name = "watchlist_user_symbol_idx", columnNames = {"user_id", "symbol"}))
public class WatchlistItem {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(columnDefinition = "char(36)")
    public UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    public User user;

    @Column(nullable = false)
    public String symbol;

    @Column(nullable = false)
    public int sortOrder = 0;

    @Column(nullable = false, columnDefinition = "datetime(6)")
    public Instant createdAt = Instant.now();
}
