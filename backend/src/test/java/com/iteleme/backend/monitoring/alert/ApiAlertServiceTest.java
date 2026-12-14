package com.iteleme.backend.monitoring.alert;

import com.iteleme.backend.monitoring.config.ApiMonitoringProperties;
import com.iteleme.backend.monitoring.model.ApiMetricObservation;
import com.iteleme.backend.monitoring.model.ApiRequestMetric;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ApiAlertServiceTest {

    @Test
    void shouldSuppressDuplicateAlertsDuringCooldown() {
        ApiMonitoringProperties properties = new ApiMonitoringProperties();
        properties.setAlertCooldownSeconds(30);
        List<ApiAlert> delivered = new ArrayList<>();
        AlertNotifier notifier = delivered::add;
        AlertRule rule = observation -> Optional.of(new ApiAlert(
                "TEST", observation.metric().endpoint(), "test", "test",
                observation.currentTps(), 1, observation.metric().completedAt()
        ));
        ApiAlertService service = new ApiAlertService(List.of(rule), List.of(notifier), properties);
        Instant startedAt = Instant.parse("2026-12-13T10:00:00Z");

        service.evaluate(observationAt(startedAt));
        service.evaluate(observationAt(startedAt.plusSeconds(10)));
        service.evaluate(observationAt(startedAt.plusSeconds(30)));

        assertEquals(2, delivered.size());
    }

    private ApiMetricObservation observationAt(Instant time) {
        return new ApiMetricObservation(
                new ApiRequestMetric("GET", "/api/businesses", 200, 5, time),
                2
        );
    }
}
