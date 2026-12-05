package com.papermarket.configuration;

import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class GatewayConfigTest {
    private static GatewayConfig config(String... pairs) {
        MockEnvironment env = new MockEnvironment();
        for (int index = 0; index < pairs.length; index += 2) {
            env.setProperty(pairs[index], pairs[index + 1]);
        }
        return new GatewayConfig(env);
    }

    private static String[] dodo(String... extra) {
        String[] base = {
                "DODO_PAYMENTS_API_KEY", "dodo_test_abc",
                "DODO_PAYMENTS_WEBHOOK_KEY", "whsec_xyz",
                "DODO_PRODUCT_ID", "pdt_1",
                "PAYMENTS_RETURN_URL", "https://app.example.com/wallet"
        };
        String[] result = new String[base.length + extra.length];
        System.arraycopy(base, 0, result, 0, base.length);
        System.arraycopy(extra, 0, result, base.length, extra.length);
        return result;
    }

    @Test
    void usesDodoTestModeByDefaultWhenFullyConfigured() {
        GatewayConfig.Config result = config(dodo("NODE_ENV", "production")).read();
        assertEquals(GatewayConfig.DODO, result.gateway());
        assertNotNull(result.dodo());
        assertEquals("test_mode", result.dodo().environment());
    }

    @Test
    void refusesKeyThatDoesNotMatchMode() {
        assertEquals(GatewayConfig.NONE,
                config(dodo("DODO_PAYMENTS_ENVIRONMENT", "live_mode")).read().gateway());
        assertEquals(GatewayConfig.DODO,
                config(dodo("DODO_PAYMENTS_API_KEY", "dodo_live_abc",
                        "DODO_PAYMENTS_ENVIRONMENT", "live_mode")).read().gateway());
    }

    @Test
    void refusesPartialDodoSetupInsteadOfFreeTopUps() {
        GatewayConfig.Config result = config(
                "DODO_PAYMENTS_API_KEY", "dodo_test_abc",
                "NODE_ENV", "development").read();
        assertEquals(GatewayConfig.NONE, result.gateway());
        assertNull(result.dodo());
    }

    @Test
    void neverEnablesFreeMockInProductionUnlessAsked() {
        assertEquals(GatewayConfig.NONE, config("NODE_ENV", "production").read().gateway());
        assertEquals(GatewayConfig.MOCK, config("NODE_ENV", "production", "PAYMENTS_MOCK", "true").read().gateway());
        assertEquals(GatewayConfig.MOCK, config("NODE_ENV", "development").read().gateway());
        assertEquals(GatewayConfig.NONE, config("NODE_ENV", "development", "PAYMENTS_MOCK", "false").read().gateway());
    }
}
