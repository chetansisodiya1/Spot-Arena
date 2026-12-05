package com.papermarket.common;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.context.request.async.AsyncRequestNotUsableException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(AppError.class)
    public ResponseEntity<ApiError> handleAppError(AppError error, HttpServletRequest request) {
        ApiError body = new ApiError(error.getCode().name(), error.getMessage(), requestId(request), error.getDetails());
        return ResponseEntity.status(error.getStatus()).body(body);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleValidation(MethodArgumentNotValidException error, HttpServletRequest request) {
        String message = error.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.joining(","));
        if (message.isBlank()) {
            message = error.getMessage();
        }
        return badRequest(message, request);
    }

    @ExceptionHandler({
            MissingServletRequestParameterException.class,
            MethodArgumentTypeMismatchException.class,
            HttpMessageNotReadableException.class,
            jakarta.validation.ConstraintViolationException.class
    })
    public ResponseEntity<ApiError> handleBadRequest(Exception error, HttpServletRequest request) {
        return badRequest(error.getMessage(), request);
    }

    @ExceptionHandler({NoHandlerFoundException.class, NoResourceFoundException.class,
            HttpRequestMethodNotSupportedException.class})
    public ResponseEntity<ApiError> handleNotFound(Exception error, HttpServletRequest request) {
        String message = error instanceof NoHandlerFoundException n
                ? "Cannot " + n.getHttpMethod() + " " + n.getRequestURL()
                : error.getMessage();
        ApiError body = new ApiError(ErrorCode.NOT_FOUND.name(), message, requestId(request), null);
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(body);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiError> handleConflict(DataIntegrityViolationException error, HttpServletRequest request) {
        ApiError body = new ApiError(ErrorCode.CONFLICT.name(), "Conflict", requestId(request), null);
        return ResponseEntity.status(HttpStatus.CONFLICT).body(body);
    }

    @ExceptionHandler(AsyncRequestNotUsableException.class)
    public void handleDisconnectedClient(AsyncRequestNotUsableException error) {
        log.debug("Client disconnected: {}", error.getMessage());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> handleUnknown(Exception error, HttpServletRequest request) {
        log.error("[{}] {}", requestId(request), error.getMessage(), error);
        String message = error.getMessage() == null ? "Internal server error" : error.getMessage();
        ApiError body = new ApiError(ErrorCode.INTERNAL_ERROR.name(), message, requestId(request), null);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(body);
    }

    private ResponseEntity<ApiError> badRequest(String message, HttpServletRequest request) {
        ApiError body = new ApiError(ErrorCode.VALIDATION_ERROR.name(), message, requestId(request), null);
        return ResponseEntity.badRequest().body(body);
    }

    private String requestId(HttpServletRequest request) {
        Object id = request.getAttribute(RequestContextFilter.REQUEST_ID_ATTR);
        return id == null ? null : id.toString();
    }
}
