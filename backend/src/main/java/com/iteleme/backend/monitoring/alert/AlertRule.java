package com.iteleme.backend.monitoring.alert;

import com.iteleme.backend.monitoring.model.ApiMetricObservation;

import java.util.Optional;

public interface AlertRule {
    Optional<ApiAlert> evaluate(ApiMetricObservation observation);
}
