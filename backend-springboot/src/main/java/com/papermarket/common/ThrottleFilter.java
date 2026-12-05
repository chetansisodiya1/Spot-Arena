package com.papermarket.common;


import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 5)
public class ThrottleFilter extends OncePerRequestFilter {
    private final long ttlMs;
    private final int limit;
    private final Map<String, Window> windows = new ConcurrentHashMap<>();

    public ThrottleFilter(@Value("${app.throttler.ttl-ms:60000}") long ttlMs,
                          @Value("${app.throttler.limit:120}") int limit) {
        this.ttlMs = ttlMs;
        this.limit = limit;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (skip(request)) {
            chain.doFilter(request, response);
            return;
        }
        String tracker = tracker(request);
        Window window = windows.computeIfAbsent(tracker, k -> new Window(System.currentTimeMillis()));
        boolean blocked;
        int count;
        synchronized (window) {
            long now = System.currentTimeMillis();
            if (now - window.start >= ttlMs) {
                window.start = now;
                window.count = 0;
            }
            window.count++;
            count = window.count;
            blocked = count > limit;
        }
        response.setHeader("X-RateLimit-Limit", String.valueOf(limit));
        response.setHeader("X-RateLimit-Remaining", String.valueOf(Math.max(0, limit - count)));
        if (blocked) {
            String requestId = (String) request.getAttribute(RequestContextFilter.REQUEST_ID_ATTR);
            String body = "{\"code\":\"RATE_LIMITED\",\"message\":\"ThrottlerException: Too Many Requests\""
                    + (requestId == null ? "" : ",\"requestId\":\"" + requestId + "\"")
                    + "}";
            response.setStatus(429);
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            response.getWriter().write(body);
            return;
        }
        chain.doFilter(request, response);
    }

    private boolean skip(HttpServletRequest request) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String path = request.getRequestURI();
        return path.startsWith("/health")
                || path.startsWith("/metrics")
                || path.startsWith("/actuator")
                || path.equals("/api/v1/payments/dodo/webhook");
    }

    private String tracker(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            try {
                MessageDigest digest = MessageDigest.getInstance("SHA-256");
                byte[] hash = digest.digest(header.substring(7).trim().getBytes(StandardCharsets.UTF_8));
                return "token:" + Base64.getUrlEncoder().withoutPadding().encodeToString(hash);
            } catch (Exception ignored) {
                // fall through to IP
            }
        }
        String ip = request.getRemoteAddr();
        return "ip:" + (ip == null ? "unknown" : ip);
    }

    private static final class Window {
        private long start;
        private int count;

        private Window(long start) {
            this.start = start;
        }
    }
}
