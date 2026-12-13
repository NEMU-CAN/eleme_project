package com.iteleme.backend.monitoring.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "app.api-monitoring")
public class ApiMonitoringProperties {
    private boolean enabled = true;
    private String bindAddress = "127.0.0.1";
    private int dashboardPort = 8888;
    private String dashboardPath = "/apistat";
    private long tpsThreshold = 20;
    private int historySeconds = 60;
    private int alertCooldownSeconds = 30;
    private int refreshIntervalMillis = 1000;

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String getBindAddress() {
        return bindAddress;
    }

    public void setBindAddress(String bindAddress) {
        this.bindAddress = bindAddress;
    }

    public int getDashboardPort() {
        return dashboardPort;
    }

    public void setDashboardPort(int dashboardPort) {
        this.dashboardPort = dashboardPort;
    }

    public String getDashboardPath() {
        return dashboardPath;
    }

    public void setDashboardPath(String dashboardPath) {
        this.dashboardPath = normalizePath(dashboardPath);
    }

    public long getTpsThreshold() {
        return tpsThreshold;
    }

    public void setTpsThreshold(long tpsThreshold) {
        this.tpsThreshold = tpsThreshold;
    }

    public int getHistorySeconds() {
        return historySeconds;
    }

    public void setHistorySeconds(int historySeconds) {
        this.historySeconds = historySeconds;
    }

    public int getAlertCooldownSeconds() {
        return alertCooldownSeconds;
    }

    public void setAlertCooldownSeconds(int alertCooldownSeconds) {
        this.alertCooldownSeconds = alertCooldownSeconds;
    }

    public int getRefreshIntervalMillis() {
        return refreshIntervalMillis;
    }

    public void setRefreshIntervalMillis(int refreshIntervalMillis) {
        this.refreshIntervalMillis = refreshIntervalMillis;
    }

    private String normalizePath(String value) {
        if (value == null || value.isBlank() || "/".equals(value.trim())) {
            return "/apistat";
        }
        String path = value.trim();
        return path.startsWith("/") ? path : "/" + path;
    }
}
