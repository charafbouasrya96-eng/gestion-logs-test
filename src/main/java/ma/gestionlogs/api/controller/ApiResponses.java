package ma.gestionlogs.api.controller;

import java.io.IOException;
import java.io.OutputStream;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.format.DateTimeParseException;

import org.bson.Document;

import com.sun.net.httpserver.HttpExchange;

public final class ApiResponses {

    private ApiResponses() {
    }

    public static void send(HttpExchange exchange, int code, Document body) throws IOException {
        byte[] bytes = body.toJson().getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.sendResponseHeaders(code, bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }

    /**
     * Repond a la requete de verification CORS (OPTIONS) que le navigateur envoie avant
     * une requete avec en-tete Authorization. Renvoie vrai si la requete a ete traitee.
     */
    public static boolean preflight(HttpExchange exchange) throws IOException {
        if (!"OPTIONS".equals(exchange.getRequestMethod())) {
            return false;
        }
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, OPTIONS");
        exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Authorization, Content-Type");
        exchange.getResponseHeaders().set("Access-Control-Max-Age", "600");
        exchange.sendResponseHeaders(204, -1);
        return true;
    }

    public static void error(HttpExchange exchange, int code, String message) throws IOException {
        send(exchange, code, new Document("error", message));
    }

    public static String queryParam(HttpExchange exchange, String name) {
        String query = exchange.getRequestURI().getRawQuery();
        if (query == null || query.isBlank()) {
            return null;
        }
        String[] pairs = query.split("&");
        for (String pair : pairs) {
            int idx = pair.indexOf('=');
            String key = idx < 0 ? pair : pair.substring(0, idx);
            String value = idx < 0 ? "" : pair.substring(idx + 1);
            String decodedKey = URLDecoder.decode(key, StandardCharsets.UTF_8);
            if (name.equals(decodedKey)) {
                return URLDecoder.decode(value, StandardCharsets.UTF_8);
            }
        }
        return null;
    }

    public static String pathId(HttpExchange exchange, String prefix) {
        String path = exchange.getRequestURI().getPath();
        if (!path.startsWith(prefix)) {
            return null;
        }
        String id = path.substring(prefix.length());
        if (id.isBlank() || id.contains("/")) {
            return null;
        }
        return id;
    }

    public static Instant parseInstant(HttpExchange exchange, String name) {
        String value = queryParam(exchange, name);
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Instant.parse(value);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Format de date invalide pour " + name + ", utilisez ISO-8601");
        }
    }

    public static int parseInt(HttpExchange exchange, String name, int defaultValue) {
        String value = queryParam(exchange, name);
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Parametre invalide : " + name);
        }
    }

    public static Integer parseOptionalInt(HttpExchange exchange, String name) {
        String value = queryParam(exchange, name);
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Parametre invalide : " + name);
        }
    }
}