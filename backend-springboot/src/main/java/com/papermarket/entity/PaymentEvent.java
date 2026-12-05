package com.papermarket.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "payment_events", uniqueConstraints =
        @UniqueConstraint(name = "payment_event_gateway_id_idx", columnNames = {"gateway", "event_id"}))
public class PaymentEvent {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(columnDefinition = "char(36)")
    public UUID id;

    @Column(nullable = false)
    public String gateway;

    @Column(nullable = false)
    public String eventId;

    @Column(nullable = false)
    public String eventType;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false)
    public Map<String, Object> payload = new HashMap<>();

    @Column(nullable = false, columnDefinition = "datetime(6)")
    public Instant receivedAt = Instant.now();

    @Column(columnDefinition = "datetime(6)")
    public Instant processedAt;
}
