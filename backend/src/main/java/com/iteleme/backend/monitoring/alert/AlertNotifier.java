package com.iteleme.backend.monitoring.alert;

public interface AlertNotifier {
    void notify(ApiAlert alert);
}
