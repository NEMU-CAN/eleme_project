package com.iteleme.backend.monitoring.alert;

import com.iteleme.backend.monitoring.config.ApiMonitoringProperties;
import com.iteleme.backend.monitoring.model.ApiMetricObservation;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class TpsThresholdAlertRule implements AlertRule {
    private final ApiMonitoringProperties properties;

    public TpsThresholdAlertRule(ApiMonitoringProperties properties) {
        this.properties = properties;
    }

    @Override
    public Optional<ApiAlert> evaluate(ApiMetricObservation observation) {
        long threshold = properties.getTpsThreshold();
        if (observation.currentTps() <= threshold) {
            return Optional.empty();
        }
        String endpoint = observation.metric().endpoint();
        return Optional.of(new ApiAlert(
                "TPS_THRESHOLD",
                endpoint,
                "API TPS 超过阈值",
                "%s 当前 TPS 为 %d，已超过阈值 %d".formatted(endpoint, observation.currentTps(), threshold),
                observation.currentTps(),
                threshold,
                observation.metric().completedAt()
        ));
    }
}
