package com.iteleme.backend.monitoring.web;

import com.iteleme.backend.monitoring.alert.ApiAlertService;
import com.iteleme.backend.monitoring.config.ApiMonitoringProperties;
import com.iteleme.backend.monitoring.core.ApiMetricsRegistry;
import com.iteleme.backend.monitoring.model.ApiMetricObservation;
import com.iteleme.backend.monitoring.model.ApiRequestMetric;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerMapping;

import java.io.IOException;
import java.time.Instant;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 20)
public class ApiMonitoringFilter extends OncePerRequestFilter {
    private final ApiMetricsRegistry registry;
    private final ApiAlertService alertService;
    private final ApiMonitoringProperties properties;

    public ApiMonitoringFilter(
            ApiMetricsRegistry registry,
            ApiAlertService alertService,
            ApiMonitoringProperties properties
    ) {
        this.registry = registry;
        this.alertService = alertService;
        this.properties = properties;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !properties.isEnabled() || "OPTIONS".equalsIgnoreCase(request.getMethod());
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        long startedAt = System.nanoTime();
        boolean failed = false;
        try {
            filterChain.doFilter(request, response);
        } catch (ServletException | IOException | RuntimeException exception) {
            failed = true;
            throw exception;
        } finally {
            long durationMillis = Math.max(0, (System.nanoTime() - startedAt) / 1_000_000);
            int status = failed && response.getStatus() < 400
                    ? HttpServletResponse.SC_INTERNAL_SERVER_ERROR
                    : response.getStatus();
            ApiRequestMetric metric = new ApiRequestMetric(
                    request.getMethod(),
                    resolvePath(request),
                    status,
                    durationMillis,
                    Instant.now()
            );
            ApiMetricObservation observation = registry.record(metric);
            alertService.evaluate(observation);
        }
    }

    private String resolvePath(HttpServletRequest request) {
        Object pattern = request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
        if (pattern != null) {
            return request.getContextPath() + pattern;
        }
        String requestUri = request.getRequestURI();
        return requestUri == null || requestUri.isBlank() ? "/" : requestUri;
    }
}
