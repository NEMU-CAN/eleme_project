package com.iteleme.backend.monitoring.model;

import java.time.Instant;

public record ApiEndpointSnapshot(
        String endpoint,
        long currentTps,
        long peakTps,
        long totalRequests,
        long errorRequests,
        double averageDurationMillis,
        int lastStatus,
        long lastDurationMillis,
        Instant lastSeenAt
) {
}
