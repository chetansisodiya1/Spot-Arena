package com.papermarket.util;

import com.papermarket.common.AppError;
import com.papermarket.common.ErrorCode;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OrderStatusesTest {
    @Test
    void allowsLifecycleTransitions() {
        assertTrue(OrderStatuses.canTransition("PENDING", "OPEN"));
        assertTrue(OrderStatuses.canTransition("OPEN", "FILLED"));
        assertTrue(OrderStatuses.canTransition("OPEN", "CANCELLED"));
        assertTrue(OrderStatuses.canTransition("TRIGGERED", "FILLED"));
    }

    @Test
    void rejectsIllegalTransitions() {
        assertFalse(OrderStatuses.canTransition("FILLED", "OPEN"));
        assertFalse(OrderStatuses.canTransition("CANCELLED", "FILLED"));

        AppError error = assertThrows(AppError.class, () -> OrderStatuses.assertTransition("FILLED", "CANCELLED"));
        assertEquals(ErrorCode.INVALID_ORDER_STATE, error.getCode());
        assertEquals(409, error.getStatus());
        assertEquals(Map.of("from", "FILLED", "to", "CANCELLED"), error.getDetails());
    }

    @Test
    void marksTerminalStates() {
        assertTrue(OrderStatuses.isTerminal("FILLED"));
        assertTrue(OrderStatuses.isTerminal("CANCELLED"));
        assertFalse(OrderStatuses.isTerminal("OPEN"));
    }
}
