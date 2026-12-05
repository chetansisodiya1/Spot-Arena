package com.papermarket.service;

import java.util.Map;

public interface MetricsService {
    void record(String method, String path, int status, long ms);

    Map<String, Object> snapshot();
}
