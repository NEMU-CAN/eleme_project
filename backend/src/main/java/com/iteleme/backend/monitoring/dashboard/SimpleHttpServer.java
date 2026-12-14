package com.iteleme.backend.monitoring.dashboard;

import com.iteleme.backend.monitoring.config.ApiMonitoringProperties;
import com.iteleme.backend.monitoring.core.ApiMetricsRegistry;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.SmartLifecycle;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Component
public class SimpleHttpServer implements SmartLifecycle {
    private static final Logger log = LoggerFactory.getLogger(SimpleHttpServer.class);

    private final ApiMetricsRegistry registry;
    private final ApiMonitoringProperties properties;
    private final ObjectMapper objectMapper;
    private volatile HttpServer server;
    private volatile ExecutorService executor;
    private volatile boolean running;

    public SimpleHttpServer(
            ApiMetricsRegistry registry,
            ApiMonitoringProperties properties,
            ObjectMapper objectMapper
    ) {
        this.registry = registry;
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    @Override
    public synchronized void start() {
        if (running || !properties.isEnabled()) {
            return;
        }
        try {
            String dashboardPath = properties.getDashboardPath();
            HttpServer created = HttpServer.create(
                    new InetSocketAddress(properties.getBindAddress(), properties.getDashboardPort()),
                    0
            );
            ExecutorService createdExecutor = Executors.newVirtualThreadPerTaskExecutor();
            created.setExecutor(createdExecutor);
            created.createContext(dashboardPath, this::serveDashboard);
            created.createContext(dashboardPath + "/api/metrics", this::serveMetrics);
            created.start();
            server = created;
            executor = createdExecutor;
            running = true;
            log.info("API 监控面板已启动: http://{}:{}{}",
                    properties.getBindAddress(), properties.getDashboardPort(), dashboardPath);
        } catch (IOException exception) {
            throw new IllegalStateException("无法启动 API 监控面板", exception);
        }
    }

    @Override
    public synchronized void stop() {
        HttpServer current = server;
        if (current != null) {
            current.stop(1);
        }
        ExecutorService currentExecutor = executor;
        if (currentExecutor != null) {
            currentExecutor.shutdown();
        }
        server = null;
        executor = null;
        running = false;
    }

    @Override
    public boolean isRunning() {
        return running;
    }

    @Override
    public int getPhase() {
        return Integer.MAX_VALUE;
    }

    private void serveDashboard(HttpExchange exchange) throws IOException {
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            send(exchange, 405, "text/plain; charset=utf-8", "Method Not Allowed".getBytes(StandardCharsets.UTF_8));
            return;
        }
        String path = exchange.getRequestURI().getPath();
        if (!properties.getDashboardPath().equals(path) && !(properties.getDashboardPath() + "/").equals(path)) {
            send(exchange, 404, "text/plain; charset=utf-8", "Not Found".getBytes(StandardCharsets.UTF_8));
            return;
        }
        ClassPathResource resource = new ClassPathResource("monitoring/apistat.html");
        String html = resource.getContentAsString(StandardCharsets.UTF_8)
                .replace("__DASHBOARD_PATH__", properties.getDashboardPath())
                .replace("__REFRESH_INTERVAL__", Integer.toString(Math.max(250, properties.getRefreshIntervalMillis())));
        send(exchange, 200, "text/html; charset=utf-8", html.getBytes(StandardCharsets.UTF_8));
    }

    private void serveMetrics(HttpExchange exchange) throws IOException {
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            send(exchange, 405, "application/json; charset=utf-8", "{\"error\":\"Method Not Allowed\"}".getBytes(StandardCharsets.UTF_8));
            return;
        }
        byte[] body = objectMapper.writeValueAsBytes(registry.snapshot());
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        send(exchange, 200, "application/json; charset=utf-8", body);
    }

    private void send(HttpExchange exchange, int status, String contentType, byte[] body) throws IOException {
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
        exchange.getResponseHeaders().set("Content-Security-Policy",
                "default-src 'self'; script-src 'unsafe-inline'; style-src 'unsafe-inline'; connect-src 'self'");
        exchange.sendResponseHeaders(status, body.length);
        try (OutputStream output = exchange.getResponseBody()) {
            output.write(body);
        }
    }
}
