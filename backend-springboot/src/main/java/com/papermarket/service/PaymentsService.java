package com.papermarket.service;

import com.papermarket.dto.Views;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface PaymentsService {
    Views.PaymentConfigView config();

    List<Views.PaymentOrderView> list(UUID userId, int limit, int offset);

    Views.CheckoutView checkout(UUID userId, int usd, String idempotencyKey);

    Views.PaymentOrderView sync(UUID userId, UUID orderId);

    Views.PaymentOrderView mockPay(UUID userId, UUID orderId);

    void handleDodoWebhook(String rawBody, Map<String, String> headers);

    void credit(UUID orderId, String eventId);
}
