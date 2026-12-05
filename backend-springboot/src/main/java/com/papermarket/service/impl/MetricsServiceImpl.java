package com.papermarket.service.impl;

import com.papermarket.service.MetricsService;


import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class MetricsServiceImpl implements MetricsService {
    private final long started = System.currentTimeMillis();
    private final AtomicLong requests = new AtomicLong();
    private final AtomicLong errors = new AtomicLong();
    private final AtomicLong latencySum = new AtomicLong();
    private final Map<String, Long> byPath = new ConcurrentHashMap<>();

    public void record(String method, String path, int status, long ms) {
        requests.incrementAndGet();
        if (status >= 400) {
            errors.incrementAndGet();
        }
        latencySum.addAndGet(ms);
        byPath.merge(method + " " + path, 1L, Long::sum);
    }

    public Map<String, Object> snapshot() {
        List<Map<String, Object>> topPaths = new ArrayList<>();
        byPath.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue(Comparator.reverseOrder()))
                .limit(20)
                .forEach(e -> topPaths.add(Map.of("path", e.getKey(), "count", e.getValue())));
        long total = requests.get();
        double avg = total == 0 ? 0 : Math.round((latencySum.get() * 100.0 / total)) / 100.0;
        return Map.of(
                "uptimeSeconds", Math.floorDiv(System.currentTimeMillis() - started, 1000),
                "requests", total,
                "errors", errors.get(),
                "averageLatencyMs", avg,
                "topPaths", topPaths);
    }
}
