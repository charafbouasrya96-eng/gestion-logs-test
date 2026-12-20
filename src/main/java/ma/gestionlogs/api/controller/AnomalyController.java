package ma.gestionlogs.api.controller;

import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.bson.Document;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import ma.gestionlogs.api.dto.AnomalyDto;
import ma.gestionlogs.api.dto.PageResult;
import ma.gestionlogs.api.service.AnomalyService;
import ma.gestionlogs.model.AnomalyLevel;

public class AnomalyController implements HttpHandler {

    private final AnomalyService service;

    public AnomalyController(AnomalyService service) {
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

            String path = exchange.getRequestURI().getPath();

            if (path.equals("/api/anomalies")) {
                AnomalyLevel level = parseLevel(exchange);
                String hostname = ApiResponses.queryParam(exchange, "hostname");
                Instant from = ApiResponses.parseInstant(exchange, "from");
                Instant to = ApiResponses.parseInstant(exchange, "to");
                int page = ApiResponses.parseInt(exchange, "page", 0);
                int size = ApiResponses.parseInt(exchange, "size", 20);
                Integer limit = ApiResponses.parseOptionalInt(exchange, "limit");

                if (page < 0) {
                    throw new IllegalArgumentException("Parametre invalide : page");
                }
                if (size <= 0 || size > 100) {
                    throw new IllegalArgumentException("Parametre invalide : size doit etre entre 1 et 100");
                }
                if (limit != null && limit <= 0) {
                    throw new IllegalArgumentException("Parametre invalide : limit");
                }

                PageResult<AnomalyDto> result = service.search(
                        level, hostname, from, to, page, size, limit);

                List<Document> docs = new ArrayList<>();
                for (AnomalyDto dto : result.getContent()) {
                    docs.add(toDocument(dto));
                }

                Document body = new Document("content", docs)
                        .append("page", result.getPage())
                        .append("size", result.getSize())
                        .append("totalElements", result.getTotalElements())
                        .append("totalPages", result.getTotalPages());

                ApiResponses.send(exchange, 200, body);
                return;
            }

            if (path.startsWith("/api/anomalies/")) {
                String id = ApiResponses.pathId(exchange, "/api/anomalies/");
                if (id == null) {
                    ApiResponses.error(exchange, 404, "Not found");
                    return;
                }
                AnomalyDto dto = service.findById(id);
                if (dto == null) {
                    ApiResponses.error(exchange, 404, "Anomaly not found");
                } else {
                    ApiResponses.send(exchange, 200, toDocument(dto));
                }
                return;
            }

            ApiResponses.error(exchange, 404, "Not found");
        } catch (IllegalArgumentException e) {
            ApiResponses.error(exchange, 400, e.getMessage());
        } catch (Exception e) {
            System.err.println("[API] " + e.getMessage());
            ApiResponses.error(exchange, 500, "Internal server error");
        }
    }

    private static AnomalyLevel parseLevel(HttpExchange exchange) {
        String value = ApiResponses.queryParam(exchange, "level");
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return AnomalyLevel.valueOf(value.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Niveau d'anomalie invalide : " + value);
        }
    }

    private static Document toDocument(AnomalyDto d) {
        return new Document("id", d.getId())
                .append("type", d.getType())
                .append("level", d.getLevel())
                .append("hostname", d.getHostname())
                .append("detectedAt", d.getDetectedAt())
                .append("windowStart", d.getWindowStart())
                .append("windowEnd", d.getWindowEnd())
                .append("observedValue", d.getObservedValue())
                .append("baselineMean", d.getBaselineMean())
                .append("baselineStdDev", d.getBaselineStdDev())
                .append("zScore", d.getZScore())
                .append("score", d.getScore())
                .append("description", d.getDescription());
    }
}