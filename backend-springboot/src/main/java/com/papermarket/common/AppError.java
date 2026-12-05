package com.papermarket.common;

public class AppError extends RuntimeException {
    private final ErrorCode code;
    private final int status;
    private final Object details;

    public AppError(ErrorCode code, int status, String message) {
        this(code, status, message, null);
    }

    public AppError(ErrorCode code, int status, String message, Object details) {
        super(message);
        this.code = code;
        this.status = status;
        this.details = details;
    }

    public ErrorCode getCode() {
        return code;
    }

    public int getStatus() {
        return status;
    }

    public Object getDetails() {
        return details;
    }
}
