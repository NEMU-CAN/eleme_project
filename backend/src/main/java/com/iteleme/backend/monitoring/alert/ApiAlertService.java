package com.iteleme.backend.monitoring.alert;

import com.iteleme.backend.monitoring.config.ApiMonitoringProperties;
import com.iteleme.backend.monitoring.model.ApiMetricObservation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class ApiAlertService {
    private static final Logger log = LoggerFactory.getLogger(ApiAlertService.class);

    private final List<AlertRule> rules;
    private final List<AlertNotifier> notifiers;
    private final ApiMonitoringProperties properties;
    private final ConcurrentMap<String, AtomicLong> nextNotificationAt = new ConcurrentHashMap<>();

    public ApiAlertService(
            List<AlertRule> rules,
            List<AlertNotifier> notifiers,
            ApiMonitoringProperties properties
    ) {
        this.rules = List.copyOf(rules);
        this.notifiers = List.copyOf(notifiers);
        this.properties = properties;
    }

    public void evaluate(ApiMetricObservation observation) {
        rules.stream()
                .map(rule -> rule.evaluate(observation))
                .flatMap(java.util.Optional::stream)
                .filter(this::acquireNotificationSlot)
                .forEach(this::send);
    }

    private boolean acquireNotificationSlot(ApiAlert alert) {
        long now = alert.occurredAt().toEpochMilli();
        long cooldownMillis = Math.max(0, properties.getAlertCooldownSeconds()) * 1000L;
        AtomicLong nextAllowed = nextNotificationAt.computeIfAbsent(
                alert.deduplicationKey(), ignored -> new AtomicLong(0)
        );
        long previous;
        do {
            previous = nextAllowed.get();
            if (now < previous) {
                return false;
            }
        } while (!nextAllowed.compareAndSet(previous, now + cooldownMillis));
        return true;
    }

    private void send(ApiAlert alert) {
        for (AlertNotifier notifier : notifiers) {
            try {
                notifier.notify(alert);
            } catch (RuntimeException exception) {
                log.error("API 告警通知器执行失败: {}", notifier.getClass().getSimpleName(), exception);
            }
        }
    }
}
