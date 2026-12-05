package com.papermarket.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "internal_transfers", indexes =
        @Index(name = "transfers_sender_created_idx", columnList = "sender_id, created_at"))
public class InternalTransfer {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(columnDefinition = "char(36)")
    public UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sender_id", nullable = false)
    public User sender;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "recipient_id", nullable = false)
    public User recipient;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "asset_id", nullable = false)
    public Asset asset;

    @Column(nullable = false, precision = 38, scale = 18)
    public BigDecimal quantity;

    @Column(nullable = false, precision = 38, scale = 18)
    public BigDecimal fee = BigDecimal.ZERO;

    public String note;

    @Column(nullable = false)
    public String status = "COMPLETED";

    @Column(nullable = false, columnDefinition = "datetime(6)")
    public Instant createdAt = Instant.now();
}
