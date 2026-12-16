package ma.gestionlogs.api.controller;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

import org.bson.Document;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import ma.gestionlogs.api.dto.HealthStatus;
import ma.gestionlogs.api.service.HealthService;

public class HealthController implements HttpHandler {

    private final HealthService service;

    public HealthController(HealthService service) {
        this.service = service;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        try {
            if (!exchange.getRequestURI().getPath().equals("/api/health")) {
                send(exchange, 404, new Document("error", "Not found"));
            } else if (!exchange.getRequestMethod().equals("GET")) {
                send(exchange, 405, new Document("error", "Method not allowed"));
            } else {
                HealthStatus health = service.check();
                send(exchange, 200, new Document("status", health.status())
                        .append("mongodb", health.mongodb())
                        .append("timestamp", health.timestamp()));
            }
        } catch (Exception e) {
            System.err.println("[API] " + e.getMessage());
            send(exchange, 500, new Document("error", "Internal server error"));
        }
    }

    private void send(HttpExchange exchange, int code, Document body) throws IOException {
        byte[] bytes = body.toJson().getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(code, bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }
}