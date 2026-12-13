package com.iteleme.backend.monitoring.alert;

import com.iteleme.backend.monitoring.config.ApiMonitoringProperties;
import com.iteleme.backend.monitoring.model.ApiMetricObservation;
import com.iteleme.backend.monitoring.model.ApiRequestMetric;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TpsThresholdAlertRuleTest {

    @Test
    void shouldAlertOnlyWhenTpsExceedsConfiguredMaximum() {
        ApiMonitoringProperties properties = new ApiMonitoringProperties();
        properties.setTpsThreshold(2);
        TpsThresholdAlertRule rule = new TpsThresholdAlertRule(properties);
        ApiRequestMetric metric = new ApiRequestMetric(
                "GET", "/api/businesses", 200, 8, Instant.parse("2026-12-13T10:00:00Z")
        );

        assertTrue(rule.evaluate(new ApiMetricObservation(metric, 2)).isEmpty());
        ApiAlert alert = rule.evaluate(new ApiMetricObservation(metric, 3)).orElseThrow();
        assertEquals("TPS_THRESHOLD", alert.rule());
        assertEquals("GET /api/businesses", alert.endpoint());
        assertEquals(3, alert.observedValue());
        assertEquals(2, alert.threshold());
    }
}
