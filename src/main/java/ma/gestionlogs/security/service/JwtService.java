
package ma.gestionlogs.security.service;

import java.util.Base64;
import java.util.Date;

import javax.crypto.SecretKey;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import ma.gestionlogs.config.AppConfig;
import ma.gestionlogs.security.model.User;

public class JwtService {

    private final SecretKey secretKey;
    private final long expirationTime;

    public JwtService() {

        String secret = AppConfig.get("jwt.secret");

        byte[] keyBytes = Base64.getDecoder().decode(secret);

        if (keyBytes.length < 32) {
            throw new IllegalStateException(
                "La clé JWT doit contenir au minimum 32 octets."
            );
        }

        this.secretKey = Keys.hmacShaKeyFor(keyBytes);

        this.expirationTime =
            AppConfig.getLong("jwt.expiration");
    }

    public String generateToken(User user) {

        Date now = new Date();

        Date expiration = new Date(
            now.getTime() + expirationTime
        );

        return Jwts.builder()
                .subject(user.getId())
                .claim("username", user.getUsername())
                .claim("role", user.getRole().name())
                .issuedAt(now)
                .expiration(expiration)
                .signWith(secretKey)
                .compact();
    }

    public Claims validateToken(String token) {

        return Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
