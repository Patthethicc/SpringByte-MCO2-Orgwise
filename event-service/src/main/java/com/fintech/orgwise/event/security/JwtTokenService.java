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

    /**
     * Creates the verifier from the shared signing secret.
     *
     * <p><b>Precondition:</b> secret is valid Base64 of at least 32 bytes.</p>
     * <p><b>Postcondition:</b> The service can verify tokens.</p>
     *
     * @param secret Base64-encoded HMAC secret, the same one Identity signs with
     */
    public JwtTokenService(@Value("${jwt.secret}") String secret) {
        this.key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));
    }

    /**
     * Verifies a token's signature and expiry and reads its claims.
     *
     * <p><b>Precondition:</b> token is non-null.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @param token compact JWT without the Bearer prefix
     * @return the caller described by the token, with an upper-case role
     * @throws io.jsonwebtoken.JwtException if the token is invalid, expired or tampered with
     * @throws IllegalArgumentException if the token has no role claim
     */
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
