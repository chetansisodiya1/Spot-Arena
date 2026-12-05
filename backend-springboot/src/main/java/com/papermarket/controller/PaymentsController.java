package com.papermarket.controller;

import com.papermarket.security.SecurityAttributes;
import com.papermarket.dto.CheckoutRequest;
import com.papermarket.common.Errors;
import com.papermarket.common.Page;
import com.papermarket.common.Pagination;
import com.papermarket.service.PaymentsService;
import com.papermarket.dto.Views;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/payments")
public class PaymentsController {
    private final PaymentsService payments;

    public PaymentsController(PaymentsService payments) {
        this.payments = payments;
    }

    @GetMapping("/config")
    public Views.PaymentConfigView config() {
        return payments.config();
    }

    @GetMapping("/orders")
    public Views.PagedView<Views.PaymentOrderView> list(
            @RequestAttribute(SecurityAttributes.USER_ATTR) Views.UserView user,
            @RequestParam Map<String, String> query) {
        Pagination pagination = Page.parsePagination(query);
        List<Views.PaymentOrderView> rows = payments.list(UUID.fromString(user.id()),
                pagination.limit(), pagination.offset());
        return paged(rows, pagination);
    }

    @PostMapping("/checkout")
    public Views.CheckoutView checkout(@RequestAttribute(SecurityAttributes.USER_ATTR) Views.UserView user,
                                       @Valid @RequestBody CheckoutRequest request) {
        return payments.checkout(UUID.fromString(user.id()), request.usd, request.idempotencyKey);
    }

    @PostMapping("/orders/{id}/sync")
    public Views.PaymentOrderView sync(@RequestAttribute(SecurityAttributes.USER_ATTR) Views.UserView user,
                                       @PathVariable String id) {
        return payments.sync(UUID.fromString(user.id()), UUID.fromString(id));
    }

    @PostMapping("/orders/{id}/mock-pay")
    public Views.PaymentOrderView mockPay(@RequestAttribute(SecurityAttributes.USER_ATTR) Views.UserView user,
                                          @PathVariable String id) {
        return payments.mockPay(UUID.fromString(user.id()), UUID.fromString(id));
    }

    private static <T> Views.PagedView<T> paged(List<T> rows, Pagination pagination) {
        boolean hasMore = rows.size() > pagination.limit();
        List<T> items = hasMore ? rows.subList(0, pagination.limit()) : rows;
        return new Views.PagedView<>(items, pagination.limit(), pagination.offset(), hasMore);
    }
}

@RestController
@RequestMapping("/api/v1/payments/dodo")
class DodoWebhookController {
    private final PaymentsService payments;

    DodoWebhookController(PaymentsService payments) {
        this.payments = payments;
    }

    @PostMapping("/webhook")
    public Map<String, Object> webhook(HttpServletRequest request,
                                       @RequestHeader Map<String, String> headers) throws IOException {
        String raw = new String(request.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        if (raw.isBlank()) {
            throw com.papermarket.common.Errors.validation("Missing body");
        }
        payments.handleDodoWebhook(raw, headers);
        return Map.of("ok", true);
    }
}
