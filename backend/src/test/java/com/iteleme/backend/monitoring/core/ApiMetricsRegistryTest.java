package com.iteleme.backend.monitoring.core;

import com.iteleme.backend.monitoring.config.ApiMonitoringProperties;
import com.iteleme.backend.monitoring.model.ApiMonitoringSnapshot;
import com.iteleme.backend.monitoring.model.ApiRequestMetric;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ApiMetricsRegistryTest {

    @Test
    void shouldAggregateTpsErrorsAndDurationByEndpoint() {
        ApiMonitoringProperties properties = new ApiMonitoringProperties();
        properties.setHistorySeconds(3);
        ApiMetricsRegistry registry = new ApiMetricsRegistry(properties);
        Instant now = Instant.parse("2026-12-13T10:00:00Z");

        registry.record(new ApiRequestMetric("GET", "/api/businesses", 200, 10, now));
        registry.record(new ApiRequestMetric("GET", "/api/businesses", 500, 30, now.plusMillis(200)));
        registry.record(new ApiRequestMetric("POST", "/api/login", 200, 20, now.plusMillis(400)));

        ApiMonitoringSnapshot snapshot = registry.snapshot(now.plusMillis(500));

        assertEquals(3, snapshot.currentTps());
        assertEquals(3, snapshot.peakTps());
        assertEquals(3, snapshot.totalRequests());
        assertEquals(1, snapshot.errorRequests());
        assertEquals(20.0, snapshot.averageDurationMillis());
        assertEquals(2, snapshot.endpoints().size());
        assertEquals("GET /api/businesses", snapshot.endpoints().getFirst().endpoint());
        assertEquals(2, snapshot.endpoints().getFirst().currentTps());
        assertEquals(1, snapshot.endpoints().getFirst().errorRequests());
        assertEquals(20.0, snapshot.endpoints().getFirst().averageDurationMillis());
        assertEquals(3, snapshot.timeline().size());
        assertEquals(3, snapshot.timeline().getLast().tps());
    }

    @Test
    void shouldReturnZeroCurrentTpsWhenNoRequestExistsInCurrentSecond() {
        ApiMonitoringProperties properties = new ApiMonitoringProperties();
        ApiMetricsRegistry registry = new ApiMetricsRegistry(properties);
        Instant requestTime = Instant.parse("2026-12-13T10:00:00Z");

        registry.record(new ApiRequestMetric("GET", "/api/tastes", 200, 5, requestTime));

        assertEquals(0, registry.snapshot(requestTime.plusSeconds(1)).currentTps());
        assertEquals(1, registry.snapshot(requestTime.plusSeconds(1)).peakTps());
    }
}
