package ma.gestionlogs.api.controller;

import java.io.IOException;

import org.bson.Document;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import ma.gestionlogs.api.dto.StatisticsDto;
import ma.gestionlogs.api.service.StatisticsService;

public class StatisticsController implements HttpHandler {

    private final StatisticsService service;

    public StatisticsController(StatisticsService service) {
        this.service = service;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        try {
            if (ApiResponses.preflight(exchange)) {
                return;
            }
            if (!"GET".equals(exchange.getRequestMethod())) {
                ApiResponses.error(exchange, 405, "Method not allowed");
                return;
            }
            if (!exchange.getRequestURI().getPath().equals("/api/statistics")) {
                ApiResponses.error(exchange, 404, "Not found");
                return;
            }

            StatisticsDto stats = service.compute();

            Document body = new Document("totalLogs", stats.getTotalLogs())
                    .append("logsBySeverity", stats.getLogsBySeverity())
                    .append("totalAnomalies", stats.getTotalAnomalies())
                    .append("anomaliesByLevel", stats.getAnomaliesByLevel())
                    .append("logsByHostname", stats.getLogsByHostname());

            ApiResponses.send(exchange, 200, body);
        } catch (Exception e) {
            System.err.println("[API] " + e.getMessage());
            ApiResponses.error(exchange, 500, "Internal server error");
        }
    }
}