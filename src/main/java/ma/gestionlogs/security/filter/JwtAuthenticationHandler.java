
package ma.gestionlogs.security.filter;

import java.io.IOException;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;

import ma.gestionlogs.security.model.Role;
import ma.gestionlogs.security.service.JwtService;

public class JwtAuthenticationHandler implements HttpHandler {

    private final HttpHandler delegate;
    private final JwtService jwtService;
    private final Set<Role> allowedRoles;

    public JwtAuthenticationHandler(
            HttpHandler delegate,
            JwtService jwtService,
            Role... allowedRoles) {

        this.delegate = delegate;
        this.jwtService = jwtService;
        this.allowedRoles = Arrays.stream(allowedRoles)
                .collect(Collectors.toUnmodifiableSet());

        if (this.allowedRoles.isEmpty()) {
            throw new IllegalArgumentException(
                    "Au moins un rôle autorisé doit être fourni.");
        }
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {

        if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
            delegate.handle(exchange);
            return;
        }

        String authorization =
                exchange.getRequestHeaders().getFirst("Authorization");

        if (authorization == null
                || !authorization.regionMatches(
                        true, 0, "Bearer ", 0, 7)) {
            unauthorized(exchange);
            return;
        }

        String token = authorization.substring(7).trim();

        if (token.isEmpty()) {
            unauthorized(exchange);
            return;
        }

        try {
            Claims claims = jwtService.validateToken(token);

            String userId = claims.getSubject();
            String username = claims.get("username", String.class);
            String roleValue = claims.get("role", String.class);

            if (userId == null || username == null || roleValue == null) {
                unauthorized(exchange);
                return;
            }

            Role role;
            try {
                role = Role.valueOf(roleValue);
            } catch (IllegalArgumentException e) {
                unauthorized(exchange);
                return;
            }

            if (!allowedRoles.contains(role)) {
                forbidden(exchange);
                return;
            }

            exchange.setAttribute("authenticatedUserId", userId);
            exchange.setAttribute("authenticatedUsername", username);
            exchange.setAttribute("authenticatedRole", role.name());

            delegate.handle(exchange);

        } catch (JwtException | IllegalArgumentException e) {
            unauthorized(exchange);
        }
    }

    private void unauthorized(HttpExchange exchange)
            throws IOException {

        ma.gestionlogs.api.controller.ApiResponses.error(
                exchange,
                401,
                "Authentification requise ou token invalide"
        );
    }

    private void forbidden(HttpExchange exchange)
            throws IOException {

        ma.gestionlogs.api.controller.ApiResponses.error(
                exchange,
                403,
                "Accès interdit : rôle insuffisant"
        );
    }
}
