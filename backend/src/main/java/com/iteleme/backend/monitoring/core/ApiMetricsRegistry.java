package com.iteleme.backend.monitoring.core;

import com.iteleme.backend.monitoring.config.ApiMonitoringProperties;
import com.iteleme.backend.monitoring.model.ApiEndpointSnapshot;
import com.iteleme.backend.monitoring.model.ApiMetricObservation;
import com.iteleme.backend.monitoring.model.ApiMonitoringSnapshot;
import com.iteleme.backend.monitoring.model.ApiRequestMetric;
import com.iteleme.backend.monitoring.model.ApiTimelinePoint;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.ConcurrentNavigableMap;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.LongAdder;

@Component
public class ApiMetricsRegistry {
    private final ApiMonitoringProperties properties;
    private final ConcurrentMap<String, EndpointMetrics> endpointMetrics = new ConcurrentHashMap<>();
    private final ConcurrentNavigableMap<Long, LongAdder> globalPerSecond = new ConcurrentSkipListMap<>();
    private final LongAdder totalRequests = new LongAdder();
    private final LongAdder errorRequests = new LongAdder();
    private final LongAdder totalDurationMillis = new LongAdder();
    private final AtomicLong peakTps = new AtomicLong();

    public ApiMetricsRegistry(ApiMonitoringProperties properties) {
        this.properties = properties;
    }

    public ApiMetricObservation record(ApiRequestMetric metric) {
        long epochSecond = metric.completedAt().getEpochSecond();
        long currentGlobalTps = increment(globalPerSecond, epochSecond);
        peakTps.accumulateAndGet(currentGlobalTps, Math::max);
        totalRequests.increment();
        totalDurationMillis.add(metric.durationMillis());
        if (metric.status() >= 400) {
            errorRequests.increment();
        }

        EndpointMetrics endpoint = endpointMetrics.computeIfAbsent(metric.endpoint(), ignored -> new EndpointMetrics());
        long endpointTps = endpoint.record(metric, epochSecond);
        prune(globalPerSecond, epochSecond);
        endpointMetrics.values().forEach(value -> value.prune(epochSecond, properties.getHistorySeconds()));
        return new ApiMetricObservation(metric, endpointTps);
    }

    public ApiMonitoringSnapshot snapshot() {
        return snapshot(Instant.now());
    }

    public ApiMonitoringSnapshot snapshot(Instant now) {
        long currentSecond = now.getEpochSecond();
        long currentTps = valueAt(globalPerSecond, currentSecond);
        long total = totalRequests.sum();
        List<ApiEndpointSnapshot> endpoints = endpointMetrics.entrySet().stream()
                .map(entry -> entry.getValue().snapshot(entry.getKey(), currentSecond))
                .sorted(Comparator.comparingLong(ApiEndpointSnapshot::totalRequests).reversed()
                        .thenComparing(ApiEndpointSnapshot::endpoint))
                .toList();

        int historySeconds = Math.max(1, properties.getHistorySeconds());
        List<ApiTimelinePoint> timeline = new ArrayList<>(historySeconds);
        for (long second = currentSecond - historySeconds + 1; second <= currentSecond; second++) {
            timeline.add(new ApiTimelinePoint(Instant.ofEpochSecond(second), valueAt(globalPerSecond, second)));
        }
        return new ApiMonitoringSnapshot(
                now,
                currentTps,
                peakTps.get(),
                total,
                errorRequests.sum(),
                total == 0 ? 0 : round((double) totalDurationMillis.sum() / total),
                properties.getTpsThreshold(),
                timeline,
                endpoints
        );
    }

    private long increment(ConcurrentNavigableMap<Long, LongAdder> values, long epochSecond) {
        LongAdder counter = values.computeIfAbsent(epochSecond, ignored -> new LongAdder());
        counter.increment();
        return counter.sum();
    }

    private long valueAt(ConcurrentNavigableMap<Long, LongAdder> values, long epochSecond) {
        LongAdder counter = values.get(epochSecond);
        return counter == null ? 0 : counter.sum();
    }

    private void prune(ConcurrentNavigableMap<Long, LongAdder> values, long nowSecond) {
        long cutoff = nowSecond - Math.max(1, properties.getHistorySeconds());
        values.headMap(cutoff, false).clear();
    }

    private static double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    private static final class EndpointMetrics {
        private final ConcurrentNavigableMap<Long, LongAdder> perSecond = new ConcurrentSkipListMap<>();
        private final LongAdder totalRequests = new LongAdder();
        private final LongAdder errorRequests = new LongAdder();
        private final LongAdder totalDurationMillis = new LongAdder();
        private final AtomicLong peakTps = new AtomicLong();
        private final AtomicLong lastStatus = new AtomicLong();
        private final AtomicLong lastDurationMillis = new AtomicLong();
        private final AtomicLong lastSeenEpochMillis = new AtomicLong();

        private long record(ApiRequestMetric metric, long epochSecond) {
            LongAdder counter = perSecond.computeIfAbsent(epochSecond, ignored -> new LongAdder());
            counter.increment();
            long currentTps = counter.sum();
            peakTps.accumulateAndGet(currentTps, Math::max);
            totalRequests.increment();
            totalDurationMillis.add(metric.durationMillis());
            if (metric.status() >= 400) {
                errorRequests.increment();
            }
            lastStatus.set(metric.status());
            lastDurationMillis.set(metric.durationMillis());
            lastSeenEpochMillis.set(metric.completedAt().toEpochMilli());
            return currentTps;
        }

        private void prune(long nowSecond, int historySeconds) {
            long cutoff = nowSecond - Math.max(1, historySeconds);
            perSecond.headMap(cutoff, false).clear();
        }

        private ApiEndpointSnapshot snapshot(String endpoint, long currentSecond) {
            long total = totalRequests.sum();
            LongAdder current = perSecond.get(currentSecond);
            long lastSeen = lastSeenEpochMillis.get();
            return new ApiEndpointSnapshot(
                    endpoint,
                    current == null ? 0 : current.sum(),
                    peakTps.get(),
                    total,
                    errorRequests.sum(),
                    total == 0 ? 0 : round((double) totalDurationMillis.sum() / total),
                    (int) lastStatus.get(),
                    lastDurationMillis.get(),
                    lastSeen == 0 ? null : Instant.ofEpochMilli(lastSeen)
            );
        }
    }
}
