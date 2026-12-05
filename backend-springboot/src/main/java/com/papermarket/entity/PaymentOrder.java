package com.papermarket.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "payment_orders", uniqueConstraints = {
        @UniqueConstraint(name = "payment_gateway_order_idx", columnNames = {"gateway", "gateway_order_id"}),
        @UniqueConstraint(name = "payment_idempotency_idx", columnNames = {"user_id", "idempotency_key"})
})
public class PaymentOrder {
    @Id
    @Column(columnDefinition = "char(36)")
    public UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    public User user;

    @Column(nullable = false)
    public String gateway = "MOCK";

    @Column(nullable = false)
    public String gatewayOrderId;

    @Column(nullable = false)
    public String status = "PENDING";

    @Column(nullable = false, precision = 20, scale = 2)
    public BigDecimal fiatAmount;

    @Column(nullable = false)
    public String fiatCurrency = "USD";

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "crypto_asset_id", nullable = false)
    public Asset cryptoAsset;

    @Column(nullable = false, precision = 38, scale = 18)
    public BigDecimal cryptoQuantity;

    @Column(nullable = false, precision = 38, scale = 18)
    public BigDecimal priceAtPurchase;

    public String checkoutUrl;

    @Column(nullable = false)
    public String idempotencyKey;

    @Column(nullable = false, columnDefinition = "datetime(6)")
    public Instant createdAt = Instant.now();

    @Column(columnDefinition = "datetime(6)")
    public Instant paidAt;
}
