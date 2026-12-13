package com.iteleme.backend.monitoring.model;

import java.time.Instant;
import java.util.List;

public record ApiMonitoringSnapshot(
        Instant generatedAt,
        long currentTps,
        long peakTps,
        long totalRequests,
        long errorRequests,
        double averageDurationMillis,
        long tpsThreshold,
        List<ApiTimelinePoint> timeline,
        List<ApiEndpointSnapshot> endpoints
) {
}
