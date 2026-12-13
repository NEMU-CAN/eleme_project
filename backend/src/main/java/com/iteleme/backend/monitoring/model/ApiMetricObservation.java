package com.iteleme.backend.monitoring.model;

public record ApiMetricObservation(ApiRequestMetric metric, long currentTps) {
}
