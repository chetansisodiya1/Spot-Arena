package com.papermarket.util;

import com.papermarket.common.Errors;


import java.util.List;
import java.util.Map;

public final class OrderStatuses {
    private static final Map<String, List<String>> TRANSITIONS = Map.of(
            "PENDING", List.of("OPEN", "CANCELLED", "REJECTED"),
            "OPEN", List.of("FILLED", "CANCELLED", "REJECTED"),
            "TRIGGERED", List.of("FILLED", "CANCELLED"),
            "FILLED", List.of(),
            "CANCELLED", List.of(),
            "REJECTED", List.of());

    private OrderStatuses() {
    }

    public static boolean canTransition(String from, String to) {
        List<String> allowed = TRANSITIONS.get(from);
        return allowed != null && allowed.contains(to);
    }

    public static void assertTransition(String from, String to) {
        if (!canTransition(from, to)) {
            throw Errors.invalidOrderState(from, to);
        }
    }

    public static boolean isTerminal(String status) {
        List<String> allowed = TRANSITIONS.get(status);
        return allowed != null && allowed.isEmpty();
    }
}
