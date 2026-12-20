package ma.gestionlogs.api.controller;

import java.io.IOException;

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
            if (ApiResponses.preflight(exchange)) {
                return;
            }
            String path = exchange.getRequestURI().getPath();

            if (!path.equals("/api/health")) {
                ApiResponses.error(exchange, 404, "Not found");
                return;
            }
            if (!"GET".equals(exchange.getRequestMethod())) {
                ApiResponses.error(exchange, 405, "Method not allowed");
                return;
            }

            HealthStatus health = service.check();
            Document body = new Document("status", health.getStatus())
                    .append("mongodb", health.getMongodb())
                    .append("timestamp", health.getTimestamp());

            ApiResponses.send(exchange, 200, body);
        } catch (Exception e) {
            System.err.println("[API] " + e.getMessage());
            ApiResponses.error(exchange, 500, "Internal server error");
        }
    }
}