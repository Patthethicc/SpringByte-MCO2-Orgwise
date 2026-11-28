package com.fintech.orgwise.common.security;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;

import javax.crypto.SecretKey;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtUtilTest {

    static final String SECRET = "dGVzdC1vbmx5LXNlY3JldC1mb3Itb3Jnd2lzZS1jb21tb24tdGVzdHMhIQ==";
    private static final SecretKey KEY = Keys.hmacShaKeyFor(Decoders.BASE64.decode(SECRET));

    private final JwtUtil jwtUtil = new JwtUtil(SECRET, Duration.ofHours(8), Duration.ofMinutes(5));

    @Test
    void generatesAndParsesAUserToken() {
        String token = jwtUtil.generateToken("ana.reyes", "ASSOCIATE", 7L);

        JwtPrincipal principal = jwtUtil.parse(token);

        assertThat(principal.username()).isEqualTo("ana.reyes");
        assertThat(principal.role()).isEqualTo("ASSOCIATE");
        assertThat(principal.officerId()).isEqualTo(7L);
    }

    @Test
    void normalisesRolePrefixAndCase() {
        String token = jwtUtil.generateToken("admin", "role_admin", 1L);

        assertThat(jwtUtil.parse(token).role()).isEqualTo("ADMIN");
    }

    @Test
    void acceptsANumericStringOfficerIdFromAnotherIssuer() {
        String token = Jwts.builder().setSubject("finance").claim(JwtUtil.ROLE_CLAIM, "FINANCE_HEAD")
                .claim(JwtUtil.OFFICER_ID_CLAIM, "42")
                .setExpiration(Date.from(Instant.now().plusSeconds(60)))
                .signWith(KEY, SignatureAlgorithm.HS256).compact();

        assertThat(jwtUtil.parse(token).officerId()).isEqualTo(42L);
    }

    @Test
    void returnsNullOfficerIdWhenTheClaimIsNotANumber() {
        String token = Jwts.builder().setSubject("svc").claim(JwtUtil.ROLE_CLAIM, "SERVICE")
                .claim(JwtUtil.OFFICER_ID_CLAIM, "not-a-number")
                .setExpiration(Date.from(Instant.now().plusSeconds(60)))
                .signWith(KEY, SignatureAlgorithm.HS256).compact();

        assertThat(jwtUtil.parse(token).officerId()).isNull();
    }

    @Test
    void rejectsABlankToken() {
        assertThatThrownBy(() -> jwtUtil.parse(" "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("empty");
    }

    @Test
    void rejectsATokenWithoutARoleClaim() {
        String token = Jwts.builder().setSubject("nobody")
                .setExpiration(Date.from(Instant.now().plusSeconds(60)))
                .signWith(KEY, SignatureAlgorithm.HS256).compact();

        assertThatThrownBy(() -> jwtUtil.parse(token))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("role");
    }

    @Test
    void rejectsAnExpiredToken() {
        String token = Jwts.builder().setSubject("finance").claim(JwtUtil.ROLE_CLAIM, "FINANCE_HEAD")
                .setExpiration(Date.from(Instant.now().minusSeconds(60)))
                .signWith(KEY, SignatureAlgorithm.HS256).compact();

        assertThatThrownBy(() -> jwtUtil.parse(token)).isInstanceOf(ExpiredJwtException.class);
    }

    @Test
    void rejectsATokenSignedWithAnotherKey() {
        SecretKey other = Keys.hmacShaKeyFor(Decoders.BASE64.decode(
                "YW5vdGhlci1zZWNyZXQtdGhhdC1pcy1ub3QtdGhlLW9yZ3dpc2Utb25lISEhIQ=="));
        String token = Jwts.builder().setSubject("finance").claim(JwtUtil.ROLE_CLAIM, "FINANCE_HEAD")
                .setExpiration(Date.from(Instant.now().plusSeconds(60)))
                .signWith(other, SignatureAlgorithm.HS256).compact();

        assertThatThrownBy(() -> jwtUtil.parse(token)).isInstanceOf(JwtException.class);
    }

    @Test
    void requiresUsernameRoleAndPositiveTtlWhenMinting() {
        assertThatThrownBy(() -> jwtUtil.generateToken(" ", "ADMIN", 1L))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("Username");
        assertThatThrownBy(() -> jwtUtil.generateToken("admin", null, 1L))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("Role");
        assertThatThrownBy(() -> jwtUtil.generateToken("admin", "ADMIN", 1L, Duration.ZERO))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("positive");
    }

    @Test
    void mintsAServiceTokenWithNoOfficerId() {
        String token = jwtUtil.generateServiceToken("reporting-service");

        JwtPrincipal principal = jwtUtil.parse(token);
        assertThat(principal.username()).isEqualTo("reporting-service");
        assertThat(principal.role()).isEqualTo(Roles.SERVICE);
        assertThat(principal.officerId()).isNull();
    }

    @Test
    void requiresAServiceName() {
        assertThatThrownBy(() -> jwtUtil.generateServiceToken(" "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Service name");
    }

    @Test
    void exposesTheConfiguredLifetimes() {
        assertThat(jwtUtil.defaultTtl()).isEqualTo(Duration.ofHours(8));
        assertThat(jwtUtil.serviceTtl()).isEqualTo(Duration.ofMinutes(5));
    }

    @Test
    void rejectsNonPositiveConfiguredLifetimes() {
        assertThatThrownBy(() -> new JwtUtil(SECRET, Duration.ZERO, Duration.ofMinutes(5)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new JwtUtil(SECRET, Duration.ofHours(1), Duration.ofSeconds(-1)))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
