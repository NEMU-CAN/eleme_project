package com.iteleme.backend.monitoring.alert;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class LoggingAlertNotifier implements AlertNotifier {
    private static final Logger log = LoggerFactory.getLogger(LoggingAlertNotifier.class);

    @Override
    public void notify(ApiAlert alert) {
        log.warn("API_MONITOR_ALERT rule={} endpoint={} observed={} threshold={} message={}",
                alert.rule(), alert.endpoint(), alert.observedValue(), alert.threshold(), alert.message());
    }
}
