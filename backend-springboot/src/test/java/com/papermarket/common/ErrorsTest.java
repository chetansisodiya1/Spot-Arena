package com.papermarket.common;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ErrorsTest {
    @Test
    void preservesDomainCodesAndDetails() {
        AppError error = Errors.insufficientFunds("Insufficient fake cash");
        assertEquals(ErrorCode.INSUFFICIENT_FUNDS, error.getCode());
        assertEquals(400, error.getStatus());
        assertEquals("Insufficient fake cash", error.getMessage());
    }

    @Test
    void invalidOrderStateCarriesTransitionDetails() {
        AppError error = Errors.invalidOrderState("FILLED", "OPEN");
        assertEquals(ErrorCode.INVALID_ORDER_STATE, error.getCode());
        assertEquals(409, error.getStatus());
        assertEquals(Map.of("from", "FILLED", "to", "OPEN"), error.getDetails());
    }
}
