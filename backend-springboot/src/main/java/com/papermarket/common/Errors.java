package com.papermarket.common;

public final class Errors {
    private Errors() {
    }

    public static AppError validation(String message) {
        return new AppError(ErrorCode.VALIDATION_ERROR, 400, message);
    }

    public static AppError validation(String message, Object details) {
        return new AppError(ErrorCode.VALIDATION_ERROR, 400, message, details);
    }

    public static AppError unauthenticated(String message) {
        return new AppError(ErrorCode.UNAUTHENTICATED, 401, message);
    }

    public static AppError forbidden(String message) {
        return new AppError(ErrorCode.FORBIDDEN, 403, message);
    }

    public static AppError notFound(String message) {
        return new AppError(ErrorCode.NOT_FOUND, 404, message);
    }

    public static AppError conflict(String message) {
        return new AppError(ErrorCode.CONFLICT, 409, message);
    }

    public static AppError conflict(String message, Object details) {
        return new AppError(ErrorCode.CONFLICT, 409, message, details);
    }

    public static AppError insufficientFunds(String message) {
        return new AppError(ErrorCode.INSUFFICIENT_FUNDS, 400, message);
    }

    public static AppError insufficientHoldings(String message) {
        return new AppError(ErrorCode.INSUFFICIENT_HOLDINGS, 400, message);
    }

    public static AppError invalidOrderState(String from, String to) {
        return new AppError(ErrorCode.INVALID_ORDER_STATE, 409,
                "Cannot move order from " + from + " to " + to,
                java.util.Map.of("from", from, "to", to));
    }

    public static AppError idempotency(String message) {
        return new AppError(ErrorCode.IDEMPOTENCY_CONFLICT, 409, message);
    }

    public static AppError rateLimited(String message) {
        return new AppError(ErrorCode.RATE_LIMITED, 429, message);
    }

    public static AppError unavailable(String message) {
        return new AppError(ErrorCode.UPSTREAM_UNAVAILABLE, 503, message);
    }
}
