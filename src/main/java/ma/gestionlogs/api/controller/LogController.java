package ma.gestionlogs.api.controller;

import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.bson.Document;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import ma.gestionlogs.api.dto.LogDto;
import ma.gestionlogs.api.dto.PageResult;
import ma.gestionlogs.api.service.LogService;

public class LogController implements HttpHandler {

    private final LogService service;

    public LogController(LogService service) {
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

            if (path.equals("/api/logs")) {
                String hostname = ApiResponses.queryParam(exchange, "hostname");
                String severity = ApiResponses.queryParam(exchange, "severity");
                String serviceName = ApiResponses.queryParam(exchange, "service");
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

                PageResult<LogDto> result = service.search(
                        hostname, severity, serviceName, from, to, page, size, limit);

                List<Document> docs = new ArrayList<>();
                for (LogDto dto : result.getContent()) {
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

            if (path.startsWith("/api/logs/")) {
                String id = ApiResponses.pathId(exchange, "/api/logs/");
                if (id == null) {
                    ApiResponses.error(exchange, 404, "Not found");
                    return;
                }
                LogDto dto = service.findById(id);
                if (dto == null) {
                    ApiResponses.error(exchange, 404, "Log not found");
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

    private static Document toDocument(LogDto d) {
        return new Document("id", d.getId())
                .append("eventTimestamp", d.getEventTimestamp())
                .append("receivedTimestamp", d.getReceivedTimestamp())
                .append("hostname", d.getHostname())
                .append("service", d.getService())
                .append("severity", d.getSeverity())
                .append("category", d.getCategory())
                .append("message", d.getMessage())
                .append("sourceAddress", d.getSourceAddress())
                .append("username", d.getUsername());
    }
}