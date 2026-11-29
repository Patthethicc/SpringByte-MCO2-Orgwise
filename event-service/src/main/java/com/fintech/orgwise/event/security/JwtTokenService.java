package com.fintech.orgwise.event.security;

import io.jsonwebtoken.*;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import java.util.Locale;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Verifies HS256 JWTs using the shared Base64 secret.
 */
@Component
public class JwtTokenService {

    private final SecretKey key;

    public JwtTokenService(@Value("${jwt.secret}") String secret) {
        this.key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));
    }

    public JwtPrincipal parse(String token) {
        Claims claims = Jwts.parserBuilder()
                .setSigningKey(key)
                .build()
                .parseClaimsJws(token)
                .getBody();

        String role = claims.get("role", String.class);
        if (role == null || role.isBlank()) {
            throw new IllegalArgumentException("Token has no role claim");
        }
        if (role.startsWith("ROLE_")) {
            role = role.substring(5);
        }

        Object id = claims.get("officerId");
        Long officer = id instanceof Number n ? n.longValue() : null;

        return new JwtPrincipal(
                officer,
                claims.getSubject(),
                role.toUpperCase(Locale.ROOT)
        );
    }
}
