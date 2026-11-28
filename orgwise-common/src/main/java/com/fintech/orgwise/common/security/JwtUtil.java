package com.fintech.orgwise.common.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Locale;

/**
 * Mints and validates the HS256 JWTs used across Orgwise.
 *
 * <p>The signing key is the Base64-encoded secret served by the Config Server
 * ({@code jwt.secret}, at least 256 bits decoded). Identity-service signs user tokens with the
 * {@code sub}, {@code role} and {@code officerId} claims; every other service only parses them.
 * A short-lived service token (role {@code SERVICE}, no {@code officerId}) lets background work
 * call an internal endpoint when there is no user request to forward.</p>
 */
@Component
public class JwtUtil {

    /** Claim holding the role name. */
    public static final String ROLE_CLAIM = "role";
    /** Claim holding the officer's numeric ID. */
    public static final String OFFICER_ID_CLAIM = "officerId";

    private static final String BEARER_PREFIX = "ROLE_";

    private final SecretKey key;
    private final Duration defaultTtl;
    private final Duration serviceTtl;

    /**
     * @param secret     Base64-encoded HMAC secret shared by all services
     * @param defaultTtl lifetime of user tokens
     * @param serviceTtl lifetime of service tokens
     * @throws IllegalArgumentException if the decoded secret is shorter than 256 bits
     */
    public JwtUtil(@Value("${jwt.secret}") String secret,
                   @Value("${jwt.ttl:PT8H}") Duration defaultTtl,
                   @Value("${jwt.service-ttl:PT5M}") Duration serviceTtl) {
        this.key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));
        this.defaultTtl = requirePositive(defaultTtl, "jwt.ttl");
        this.serviceTtl = requirePositive(serviceTtl, "jwt.service-ttl");
    }

    /**
     * Mints a user token with the default lifetime.
     *
     * @param username  JWT subject
     * @param role      role name, with or without {@code ROLE_}
     * @param officerId officer ID, may be {@code null}
     * @return a compact JWT
     */
    public String generateToken(String username, String role, Long officerId) {
        return generateToken(username, role, officerId, defaultTtl);
    }

    /**
     * Mints a user token with an explicit lifetime.
     *
     * @param username  JWT subject
     * @param role      role name, with or without {@code ROLE_}
     * @param officerId officer ID, may be {@code null}
     * @param ttl       token lifetime, must be positive
     * @return a compact JWT
     * @throws IllegalArgumentException if the username, role or lifetime is missing/invalid
     */
    public String generateToken(String username, String role, Long officerId, Duration ttl) {
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Username is required to mint a token");
        }
        if (role == null || role.isBlank()) {
            throw new IllegalArgumentException("Role is required to mint a token");
        }
        Duration lifetime = requirePositive(ttl, "token ttl");
        Instant now = Instant.now();
        var builder = Jwts.builder()
                .setSubject(username.trim())
                .claim(ROLE_CLAIM, normaliseRole(role))
                .setIssuedAt(Date.from(now))
                .setExpiration(Date.from(now.plus(lifetime)));
        if (officerId != null) {
            builder.claim(OFFICER_ID_CLAIM, officerId);
        }
        return builder.signWith(key, SignatureAlgorithm.HS256).compact();
    }

    /**
     * Mints a short-lived token for work that has no user behind it.
     *
     * @param serviceName subject of the token, normally {@code spring.application.name}
     * @return a compact JWT with role {@link Roles#SERVICE}
     * @throws IllegalArgumentException if the service name is blank
     */
    public String generateServiceToken(String serviceName) {
        if (serviceName == null || serviceName.isBlank()) {
            throw new IllegalArgumentException("Service name is required to mint a service token");
        }
        Instant now = Instant.now();
        return Jwts.builder()
                .setSubject(serviceName.trim())
                .claim(ROLE_CLAIM, Roles.SERVICE)
                .setIssuedAt(Date.from(now))
                .setExpiration(Date.from(now.plus(serviceTtl)))
                .signWith(key, SignatureAlgorithm.HS256)
                .compact();
    }

    /**
     * Parses and verifies a token (signature and expiry).
     *
     * @param token compact JWT without the {@code Bearer } prefix
     * @return the caller described by the token
     * @throws JwtException             if the token is invalid, expired or tampered with
     * @throws IllegalArgumentException if the token is blank or has no role claim
     */
    public JwtPrincipal parse(String token) {
        if (token == null || token.isBlank()) {
            throw new IllegalArgumentException("Token is empty");
        }
        Claims claims = Jwts.parserBuilder().setSigningKey(key).build().parseClaimsJws(token).getBody();
        String role = claims.get(ROLE_CLAIM, String.class);
        if (role == null || role.isBlank()) {
            throw new IllegalArgumentException("Token has no role claim");
        }
        return new JwtPrincipal(toLong(claims.get(OFFICER_ID_CLAIM)), claims.getSubject(),
                normaliseRole(role));
    }

    /**
     * @return lifetime of a normal user token
     */
    public Duration defaultTtl() {
        return defaultTtl;
    }

    /**
     * @return lifetime of a service token
     */
    public Duration serviceTtl() {
        return serviceTtl;
    }

    private static String normaliseRole(String role) {
        String normalised = role.trim().toUpperCase(Locale.ROOT);
        return normalised.startsWith(BEARER_PREFIX) ? normalised.substring(BEARER_PREFIX.length()) : normalised;
    }

    private static Duration requirePositive(Duration value, String name) {
        if (value == null || value.isZero() || value.isNegative()) {
            throw new IllegalArgumentException(name + " must be positive");
        }
        return value;
    }

    private static Long toLong(Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        if (value instanceof String text && !text.isBlank()) {
            try {
                return Long.parseLong(text.trim());
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return null;
    }
}
