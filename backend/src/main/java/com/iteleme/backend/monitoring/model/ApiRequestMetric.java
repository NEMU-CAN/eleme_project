package com.iteleme.backend.monitoring.model;

import java.time.Instant;

public record ApiRequestMetric(
        String method,
        String path,
        int status,
        long durationMillis,
        Instant completedAt
) {
    public String endpoint() {
        return method + " " + path;
    }
}
