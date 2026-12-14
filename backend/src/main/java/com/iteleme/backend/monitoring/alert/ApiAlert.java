package com.iteleme.backend.monitoring.alert;

import java.time.Instant;

public record ApiAlert(
        String rule,
        String endpoint,
        String title,
        String message,
        long observedValue,
        long threshold,
        Instant occurredAt
) {
    public String deduplicationKey() {
        return rule + ":" + endpoint;
    }
}
