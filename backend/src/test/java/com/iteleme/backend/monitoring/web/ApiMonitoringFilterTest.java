package com.iteleme.backend.monitoring.web;

import com.iteleme.backend.monitoring.alert.ApiAlertService;
import com.iteleme.backend.monitoring.config.ApiMonitoringProperties;
import com.iteleme.backend.monitoring.core.ApiMetricsRegistry;
import com.iteleme.backend.monitoring.model.ApiMonitoringSnapshot;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.servlet.HandlerMapping;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ApiMonitoringFilterTest {

    @Test
    void shouldGroupRequestsBySpringRouteTemplate() throws Exception {
        ApiMonitoringProperties properties = new ApiMonitoringProperties();
        ApiMetricsRegistry registry = new ApiMetricsRegistry(properties);
        ApiAlertService alertService = new ApiAlertService(List.of(), List.of(), properties);
        ApiMonitoringFilter filter = new ApiMonitoringFilter(registry, alertService, properties);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/businesses/42");
        request.setContextPath("/api");
        request.setAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE, "/businesses/{businessId}");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, new MockFilterChain());

        ApiMonitoringSnapshot snapshot = registry.snapshot(Instant.now());
        assertEquals(1, snapshot.totalRequests());
        assertEquals("GET /api/businesses/{businessId}", snapshot.endpoints().getFirst().endpoint());
    }

    @Test
    void shouldIgnoreCorsPreflightRequests() throws Exception {
        ApiMonitoringProperties properties = new ApiMonitoringProperties();
        ApiMetricsRegistry registry = new ApiMetricsRegistry(properties);
        ApiMonitoringFilter filter = new ApiMonitoringFilter(
                registry, new ApiAlertService(List.of(), List.of(), properties), properties
        );

        filter.doFilter(
                new MockHttpServletRequest("OPTIONS", "/api/businesses"),
                new MockHttpServletResponse(),
                new MockFilterChain()
        );

        assertEquals(0, registry.snapshot().totalRequests());
    }
}
