package com.papermarket.service.impl;

import com.papermarket.common.Errors;
import com.papermarket.configuration.GatewayConfig;
import com.papermarket.dto.Views;
import com.papermarket.entity.Asset;
import com.papermarket.entity.Order;
import com.papermarket.entity.PaymentEvent;
import com.papermarket.entity.PaymentOrder;
import com.papermarket.entity.User;
import com.papermarket.entity.Wallet;
import com.papermarket.repository.AssetRepository;
import com.papermarket.repository.PaymentEventRepository;
import com.papermarket.repository.PaymentOrderRepository;
import com.papermarket.repository.UserRepository;
import com.papermarket.repository.WalletRepository;
import com.papermarket.service.PaymentsService;
import com.papermarket.service.WalletService;
import com.papermarket.util.Constants;
import com.papermarket.util.Time;


import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.databind.json.JsonMapper;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class PaymentsServiceImpl implements PaymentsService {
    private static final Logger log = LoggerFactory.getLogger(PaymentsServiceImpl.class);
    private static final Duration CHECKOUT_TTL = Duration.ofHours(24);
    private static final long WEBHOOK_TOLERANCE_SECONDS = 300;

    private final WalletService walletsService;
    private final WalletRepository wallets;
    private final PaymentOrderRepository orders;
    private final PaymentEventRepository events;
    private final AssetRepository assets;
    private final UserRepository users;
    private final GatewayConfig gatewayConfig;
    private final JsonMapper json;

    private String rejectedKey;

    @PersistenceContext
    private EntityManager entityManager;

    public PaymentsServiceImpl(WalletService walletsService, WalletRepository wallets,
                           PaymentOrderRepository orders, PaymentEventRepository events,
                           AssetRepository assets, UserRepository users,
                           GatewayConfig gatewayConfig, JsonMapper json) {
        this.walletsService = walletsService;
        this.wallets = wallets;
        this.orders = orders;
        this.events = events;
        this.assets = assets;
        this.users = users;
        this.gatewayConfig = gatewayConfig;
        this.json = json;
    }

    public Views.PaymentConfigView config() {
        GatewayConfig.Config config = gateway();
        return new Views.PaymentConfigView(config.gateway(),
                GatewayConfig.DODO.equals(config.gateway()) && config.dodo().testMode(),
                Constants.CASH_PER_USD, Constants.TOPUP_MIN_USD, Constants.TOPUP_MAX_USD);
    }

    @Transactional
    public List<Views.PaymentOrderView> list(UUID userId, int limit, int offset) {
        orders.failExpired(userId, Instant.now().minus(CHECKOUT_TTL));
        List<PaymentOrder> rows = orders.findByUser_IdOrderByCreatedAtDesc(userId,
                PageRequest.of(0, offset + limit + 1));
        int from = Math.min(offset, rows.size());
        List<Views.PaymentOrderView> result = new ArrayList<>();
        for (PaymentOrder order : rows.subList(from, rows.size())) {
            result.add(toView(order));
        }
        return result;
    }

    @Transactional
    public Views.CheckoutView checkout(UUID userId, int usd, String idempotencyKey) {
        Double cash = Constants.paperCashFor(usd);
        if (cash == null) {
            throw Errors.validation("Choose a whole-dollar amount from $" + Constants.TOPUP_MIN_USD
                    + " to $" + Constants.TOPUP_MAX_USD);
        }
        GatewayConfig.Config config = gateway();
        if (GatewayConfig.NONE.equals(config.gateway())) {
            log.warn("Top-up refused: {}", config.reason());
            throw Errors.unavailable("Buying paper cash is not available right now");
        }

        PaymentOrder existing = orders.findByUser_IdAndIdempotencyKey(userId, idempotencyKey).orElse(null);
        if (existing != null) {
            return new Views.CheckoutView(toView(existing),
                    "PENDING".equals(existing.status) ? existing.checkoutUrl : null);
        }

        UUID cashAssetId = assets.findIdBySymbol("USDC")
                .orElseThrow(() -> Errors.unavailable("Cash asset missing"));
        Asset cashAsset = assets.findById(cashAssetId)
                .orElseThrow(() -> Errors.unavailable("Cash asset missing"));

        UUID orderId = UUID.randomUUID();
        String gatewayOrderId;
        String checkoutUrl = null;

        if (GatewayConfig.DODO.equals(config.gateway())) {
            GatewayConfig.Dodo dodo = config.dodo();
            User user = users.findById(userId).orElse(null);
            String email = user != null ? user.email : null;
            String name = user != null ? (user.displayName != null && !user.displayName.isBlank()
                    ? user.displayName : user.username) : null;
            String returnUrl = dodo.returnUrl();
            if (returnUrl.contains("?")) {
                returnUrl += "&order=" + orderId;
            } else {
                returnUrl += "?order=" + orderId;
            }
            Map<String, Object> body = new LinkedHashMap<>();
            Map<String, Object> cart = new LinkedHashMap<>();
            cart.put("product_id", dodo.productId());
            cart.put("quantity", 1);
            cart.put("amount", usd * 100);
            body.put("product_cart", List.of(cart));
            if (email != null && !email.endsWith("@placeholder.local")) {
                Map<String, Object> customer = new LinkedHashMap<>();
                customer.put("email", email);
                customer.put("name", name);
                body.put("customer", customer);
            }
            body.put("return_url", returnUrl);
            body.put("metadata", Map.of("order_id", orderId.toString(), "user_id", userId.toString(),
                    "paper_cash", cash));
            Map<?, ?> session = callDodo(dodo, "POST", "/checkouts", body);
            Object url = session.get("checkout_url");
            if (url == null) {
                throw Errors.unavailable("Checkout could not be started");
            }
            gatewayOrderId = String.valueOf(session.get("session_id"));
            checkoutUrl = String.valueOf(url);
        } else {
            gatewayOrderId = "mock-" + orderId;
        }

        PaymentOrder order = new PaymentOrder();
        order.id = orderId;
        order.user = users.getReferenceById(userId);
        order.gateway = GatewayConfig.DODO.equals(config.gateway()) ? "DODO" : "MOCK";
        order.gatewayOrderId = gatewayOrderId;
        order.fiatAmount = BigDecimal.valueOf(usd).setScale(2);
        order.fiatCurrency = "USD";
        order.cryptoAsset = cashAsset;
        order.cryptoQuantity = BigDecimal.valueOf(cash);
        order.priceAtPurchase = BigDecimal.ONE;
        order.checkoutUrl = checkoutUrl;
        order.idempotencyKey = idempotencyKey;
        order.status = "PENDING";
        order.createdAt = Instant.now();
        entityManager.persist(order);
        entityManager.flush();
        return new Views.CheckoutView(toView(order), checkoutUrl);
    }

    @Transactional
    public Views.PaymentOrderView sync(UUID userId, UUID orderId) {
        PaymentOrder order = ownedOrder(userId, orderId);
        GatewayConfig.Config config = gateway();
        if ("DODO".equals(order.gateway) && "PENDING".equals(order.status)
                && GatewayConfig.DODO.equals(config.gateway())) {
            Map<?, ?> session = callDodo(config.dodo(), "GET",
                    "/checkouts/" + order.gatewayOrderId, null);
            Object paymentId = session.get("payment_id");
            if (paymentId != null) {
                reconcile(String.valueOf(paymentId));
            }
        }
        return toView(orderById(order.id));
    }

    @Transactional
    public Views.PaymentOrderView mockPay(UUID userId, UUID orderId) {
        if (!GatewayConfig.MOCK.equals(gatewayConfig.read().gateway())) {
            throw Errors.notFound("Not found");
        }
        PaymentOrder order = ownedOrder(userId, orderId);
        if (!"MOCK".equals(order.gateway)) {
            throw Errors.validation("Not a simulated order");
        }
        credit(order.id, "mock:" + order.id);
        return toView(orderById(order.id));
    }

    @Transactional
    public void handleDodoWebhook(String rawBody, Map<String, String> headers) {
        GatewayConfig.Config config = gatewayConfig.read();
        if (!GatewayConfig.DODO.equals(config.gateway())) {
            throw Errors.unavailable("Dodo is not configured");
        }
        verifySignature(rawBody, headers, config.dodo().webhookKey());

        Map<?, ?> event = parse(rawBody);
        String type = String.valueOf(event.get("type"));
        if (!"payment.succeeded".equals(type) && !"payment.failed".equals(type)
                && !"payment.cancelled".equals(type)) {
            return;
        }
        Map<?, ?> data = event.get("data") instanceof Map<?, ?> map ? map : Map.of();
        String sessionId = data.get("checkout_session_id") == null ? null : String.valueOf(data.get("checkout_session_id"));
        String orderId = null;
        if (data.get("metadata") instanceof Map<?, ?> metadata && metadata.get("order_id") != null) {
            orderId = String.valueOf(metadata.get("order_id"));
        }
        PaymentOrder ours = findDodoOrder(sessionId, orderId);
        if (ours == null) {
            log.debug("Dodo payment {} is not a PaperMarket order; ignored", data.get("payment_id"));
            return;
        }
        reconcile(String.valueOf(data.get("payment_id")));
    }

    private PaymentOrder findDodoOrder(String sessionId, String orderId) {
        if (sessionId != null && !sessionId.isEmpty()) {
            PaymentOrder bySession = orders.findByGatewayAndGatewayOrderId("DODO", sessionId).orElse(null);
            if (bySession != null) {
                return bySession;
            }
        }
        if (orderId != null && orderId.matches("^[0-9a-fA-F-]{36}$")) {
            PaymentOrder byId = orders.findById(UUID.fromString(orderId)).orElse(null);
            if (byId != null && "DODO".equals(byId.gateway)) {
                return byId;
            }
        }
        return null;
    }

    private void reconcile(String paymentId) {
        GatewayConfig.Config config = gatewayConfig.read();
        if (!GatewayConfig.DODO.equals(config.gateway())) {
            return;
        }
        Map<?, ?> payment = callDodo(config.dodo(), "GET", "/payments/" + paymentId, null);
        Object sessionId = payment.get("checkout_session_id");
        if (sessionId == null) {
            log.warn("Dodo payment {} has no checkout session; ignored", paymentId);
            return;
        }
        PaymentOrder order = orders.findByGatewayAndGatewayOrderId("DODO", String.valueOf(sessionId))
                .orElse(null);
        if (order == null) {
            log.warn("Dodo payment {} matches no order (session {}); ignored", paymentId, sessionId);
            return;
        }
        String status = String.valueOf(payment.get("status"));
        if ("succeeded".equals(status)) {
            credit(order.id, "dodo:" + paymentId);
        } else if ("failed".equals(status) || "cancelled".equals(status)) {
            orders.fail(order.id);
        }
    }

    @Transactional
    public void credit(UUID orderId, String eventId) {
        PaymentOrder order = orders.lockById(orderId).orElse(null);
        if (order == null || "PAID".equals(order.status)) {
            return;
        }
        if (events.findByGatewayAndEventId(order.gateway, eventId).isPresent()) {
            return;
        }
        PaymentEvent event = new PaymentEvent();
        event.gateway = order.gateway;
        event.eventId = eventId;
        event.eventType = "payment.succeeded";
        event.payload = Map.of("orderId", order.id.toString());
        event.processedAt = Instant.now();
        events.save(event);

        UUID userId = order.user.id;
        UUID assetId = order.cryptoAsset.id;
        walletsService.ensureWallets(userId, List.of(assetId));
        Wallet wallet = wallets.lockByUserAndAsset(userId, assetId, "SPOT")
                .orElseThrow(() -> Errors.unavailable("Cash wallet missing"));
        BigDecimal balance = wallet.balance.add(order.cryptoQuantity);
        order.status = "PAID";
        order.paidAt = Instant.now();
        orders.save(order);
        wallet.balance = balance;
        wallet.updatedAt = Instant.now();
        wallets.save(wallet);
        walletsService.addLedger(userId, wallet, assetId, "TOPUP", order.cryptoQuantity, balance,
                "PAYMENT", order.id.toString(),
                "Bought $" + order.cryptoQuantity.stripTrailingZeros().toPlainString()
                        + " paper cash for $" + order.fiatAmount.toPlainString());
        log.info("Order {}: credited {} paper cash to {} ({})", order.id, order.cryptoQuantity, userId, eventId);
    }

    private GatewayConfig.Config gateway() {
        GatewayConfig.Config config = gatewayConfig.read();
        if (GatewayConfig.DODO.equals(config.gateway()) && config.dodo().apiKey().equals(rejectedKey)) {
            return GatewayConfig.Config.none("Dodo rejected DODO_PAYMENTS_API_KEY (401)");
        }
        return config;
    }

    private Map<?, ?> callDodo(GatewayConfig.Dodo config, String method, String path, Object body) {
        String base = config.baseUrl() != null ? config.baseUrl()
                : ("live_mode".equals(config.environment()) ? "https://live.dodopayments.com" : "https://test.dodopayments.com");
        try {
            RestClient client = RestClient.builder().baseUrl(base).build();
            RestClient.RequestBodySpec request = client.method(org.springframework.http.HttpMethod.valueOf(method))
                    .uri(path)
                    .header("Authorization", "Bearer " + config.apiKey())
                    .contentType(MediaType.APPLICATION_JSON);
            RestClient.RequestBodySpec withBody = body == null ? request : request.body(json.writeValueAsString(body));
            String response = withBody.retrieve().body(String.class);
            return response == null || response.isBlank() ? Map.of() : parse(response);
        } catch (RestClientResponseException error) {
            if (error.getStatusCode().value() == 401) {
                if (!config.apiKey().equals(rejectedKey)) {
                    log.error("Dodo rejected DODO_PAYMENTS_API_KEY (401): it was revoked or rotated. Payments are off until a new key is set and the API restarts.");
                }
                rejectedKey = config.apiKey();
                throw Errors.unavailable("Payments are unavailable right now");
            }
            log.warn("Dodo {} {} failed: {}", method, path, error.getMessage());
            throw Errors.unavailable("Payments are unavailable right now");
        } catch (RuntimeException error) {
            log.warn("Dodo {} {} failed: {}", method, path, error.getMessage());
            throw Errors.unavailable("Payments are unavailable right now");
        }
    }

    private void verifySignature(String rawBody, Map<String, String> headers, String secret) {
        String id = header(headers, "webhook-id");
        String timestamp = header(headers, "webhook-timestamp");
        String signatures = header(headers, "webhook-signature");
        if (id == null || timestamp == null || signatures == null) {
            throw Errors.unauthenticated("Invalid webhook signature");
        }
        long sent;
        try {
            sent = Long.parseLong(timestamp);
        } catch (NumberFormatException error) {
            throw Errors.unauthenticated("Invalid webhook signature");
        }
        if (Math.abs(Instant.now().getEpochSecond() - sent) > WEBHOOK_TOLERANCE_SECONDS) {
            throw Errors.unauthenticated("Invalid webhook signature");
        }
        String key = secret.startsWith("whsec_") ? secret.substring("whsec_".length()) : secret;
        byte[] keyBytes;
        try {
            keyBytes = Base64.getDecoder().decode(key);
        } catch (IllegalArgumentException error) {
            keyBytes = key.getBytes(StandardCharsets.UTF_8);
        }
        byte[] expected = hmac(keyBytes, (id + "." + timestamp + "." + rawBody).getBytes(StandardCharsets.UTF_8));
        boolean valid = false;
        for (String part : signatures.trim().split("\\s+")) {
            String candidate = part.startsWith("v1,") ? part.substring(3) : part;
            byte[] provided;
            try {
                provided = Base64.getDecoder().decode(candidate);
            } catch (IllegalArgumentException error) {
                continue;
            }
            if (MessageDigest.isEqual(expected, provided)) {
                valid = true;
                break;
            }
        }
        if (!valid) {
            log.warn("Rejected Dodo webhook {}: invalid signature", id);
            throw Errors.unauthenticated("Invalid webhook signature");
        }
    }

    private static byte[] hmac(byte[] key, byte[] payload) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(key, "HmacSHA256"));
            return mac.doFinal(payload);
        } catch (Exception error) {
            throw new IllegalStateException("HmacSHA256 unavailable", error);
        }
    }

    private static String header(Map<String, String> headers, String name) {
        for (Map.Entry<String, String> entry : headers.entrySet()) {
            if (entry.getKey().equalsIgnoreCase(name)) {
                return entry.getValue();
            }
        }
        return null;
    }

    private Map<?, ?> parse(String raw) {
        try {
            return json.readValue(raw, Map.class);
        } catch (RuntimeException error) {
            throw Errors.validation("Invalid JSON body");
        }
    }

    private PaymentOrder ownedOrder(UUID userId, UUID orderId) {
        PaymentOrder order = orderById(orderId);
        if (!order.user.id.equals(userId)) {
            throw Errors.forbidden("Forbidden");
        }
        return order;
    }

    private PaymentOrder orderById(UUID orderId) {
        return orders.findById(orderId).orElseThrow(() -> Errors.notFound("Payment order not found"));
    }

    private Views.PaymentOrderView toView(PaymentOrder order) {
        return new Views.PaymentOrderView(
                order.id.toString(), order.gateway, order.status,
                order.fiatAmount.doubleValue(), order.fiatCurrency,
                order.cryptoAsset.symbol, order.cryptoQuantity.doubleValue(),
                order.priceAtPurchase.doubleValue(),
                "PENDING".equals(order.status) ? order.checkoutUrl : null,
                Time.iso(order.createdAt),
                order.paidAt == null ? null : Time.iso(order.paidAt));
    }
}
