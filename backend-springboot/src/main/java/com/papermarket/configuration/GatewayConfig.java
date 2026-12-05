package com.papermarket.configuration;

import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class GatewayConfig {
    public static final String DODO = "dodo";
    public static final String MOCK = "mock";
    public static final String NONE = "none";

    private final Environment env;

    public GatewayConfig(Environment env) {
        this.env = env;
    }

    public record Dodo(String apiKey, String webhookKey, String environment, String productId,
                       String returnUrl, String baseUrl) {
        public boolean testMode() {
            return "test_mode".equals(environment);
        }
    }

    public record Config(String gateway, Dodo dodo, String reason) {
        public static Config mock() {
            return new Config(MOCK, null, null);
        }

        public static Config none(String reason) {
            return new Config(NONE, null, reason);
        }
    }

    public Config read() {
        String apiKey = trim(env.getProperty("DODO_PAYMENTS_API_KEY"));
        if (apiKey != null && !apiKey.isEmpty()) {
            List<String> missing = new ArrayList<>();
            for (String name : List.of("DODO_PAYMENTS_WEBHOOK_KEY", "DODO_PRODUCT_ID", "PAYMENTS_RETURN_URL")) {
                if (trim(env.getProperty(name)) == null || trim(env.getProperty(name)).isEmpty()) {
                    missing.add(name);
                }
            }
            if (!missing.isEmpty()) {
                return Config.none("Dodo is missing " + String.join(", ", missing));
            }
            String environment = "live_mode".equals(env.getProperty("DODO_PAYMENTS_ENVIRONMENT")) ? "live_mode" : "test_mode";
            if (("live_mode".equals(environment)) != apiKey.startsWith("dodo_live_")
                    && apiKey.matches("^dodo_(test|live)_.*")) {
                return Config.none("DODO_PAYMENTS_API_KEY does not match DODO_PAYMENTS_ENVIRONMENT=" + environment);
            }
            String baseUrl = trim(env.getProperty("DODO_PAYMENTS_BASE_URL"));
            return new Config(DODO, new Dodo(
                    apiKey,
                    trim(env.getProperty("DODO_PAYMENTS_WEBHOOK_KEY")),
                    environment,
                    trim(env.getProperty("DODO_PRODUCT_ID")),
                    trim(env.getProperty("PAYMENTS_RETURN_URL")),
                    baseUrl == null || baseUrl.isEmpty() ? null : baseUrl), null);
        }
        boolean mock = "true".equals(env.getProperty("PAYMENTS_MOCK"))
                || (!"false".equals(env.getProperty("PAYMENTS_MOCK"))
                && !"production".equals(env.getProperty("NODE_ENV")));
        return mock ? Config.mock() : Config.none("No payment gateway configured");
    }

    private static String trim(String value) {
        return value == null ? null : value.trim();
    }
}
