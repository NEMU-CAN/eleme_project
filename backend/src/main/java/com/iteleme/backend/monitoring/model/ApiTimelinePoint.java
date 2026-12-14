package com.iteleme.backend.monitoring.model;

import java.time.Instant;

public record ApiTimelinePoint(Instant time, long tps) {
}
