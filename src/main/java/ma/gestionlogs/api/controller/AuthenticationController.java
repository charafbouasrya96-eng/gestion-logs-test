
package ma.gestionlogs.api.controller;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

import org.bson.Document;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import ma.gestionlogs.api.dto.LoginRequest;
import ma.gestionlogs.api.dto.RegisterRequest;
import ma.gestionlogs.security.model.User;
import ma.gestionlogs.security.service.AuthenticationService;

public class AuthenticationController implements HttpHandler {

    private static final int MAX_BODY_SIZE = 16 * 1024;

    private final AuthenticationService service;

    public AuthenticationController(AuthenticationService service) {
        this.service = service;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {

        try {
            if (ApiResponses.preflight(exchange)) {
                return;
            }

            if (!"POST".equals(exchange.getRequestMethod())) {
                ApiResponses.error(exchange, 405, "Method not allowed");
                return;
            }

            String path = exchange.getRequestURI().getPath();

            if ("/api/auth/register".equals(path)) {
                handleRegister(exchange);
                return;
            }

            if ("/api/auth/login".equals(path)) {
                handleLogin(exchange);
                return;
            }

            ApiResponses.error(exchange, 404, "Not found");

        } catch (IllegalArgumentException e) {
            ApiResponses.error(exchange, 400, e.getMessage());

        } catch (Exception e) {
            System.err.println("[AUTH API] " + e.getMessage());
            ApiResponses.error(exchange, 500, "Internal server error");
        }
    }

    private void handleRegister(HttpExchange exchange) throws IOException {

        Document json = readJsonBody(exchange);

        RegisterRequest request = new RegisterRequest(
                json.getString("username"),
                json.getString("email"),
                json.getString("password")
        );

        User user = service.register(
                request.getUsername(),
                request.getEmail(),
                request.getPassword()
        );

        // Ne jamais retourner le hash ni le salt du mot de passe.
        Document response = new Document("message", "Inscription réussie")
                .append("user", new Document("id", user.getId())
                        .append("username", user.getUsername())
                        .append("email", user.getEmail())
                        .append("role", user.getRole().name()));

        ApiResponses.send(exchange, 201, response);
    }

    private void handleLogin(HttpExchange exchange) throws IOException {

        Document json = readJsonBody(exchange);

        LoginRequest request = new LoginRequest(
                json.getString("email"),
                json.getString("password")
        );

        Optional<String> token = service.login(
                request.getEmail(),
                request.getPassword()
        );

        if (token.isEmpty()) {
            ApiResponses.error(
                    exchange,
                    401,
                    "Email ou mot de passe incorrect"
            );
            return;
        }

        Document response = new Document("message", "Authentification réussie")
                .append("token", token.get())
                .append("tokenType", "Bearer");

        ApiResponses.send(exchange, 200, response);
    }

    private Document readJsonBody(HttpExchange exchange) throws IOException {

        byte[] body = exchange.getRequestBody().readNBytes(MAX_BODY_SIZE + 1);

        if (body.length == 0) {
            throw new IllegalArgumentException("Corps de requête vide");
        }

        if (body.length > MAX_BODY_SIZE) {
            throw new IllegalArgumentException("Corps de requête trop volumineux");
        }

        try {
            return Document.parse(
                    new String(body, StandardCharsets.UTF_8)
            );
        } catch (org.bson.json.JsonParseException e) {
            throw new IllegalArgumentException("JSON invalide");
        }
    }
}
