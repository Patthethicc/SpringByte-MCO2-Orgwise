package com.fintech.orgwise.gateway.filter;

import com.fintech.orgwise.common.security.JwtUtil;
import io.jsonwebtoken.MalformedJwtException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class JwtAuthenticationFilterTest {

    private final JwtUtil jwtUtil = mock(JwtUtil.class);
    private final JwtAuthenticationFilter filter = new JwtAuthenticationFilter(jwtUtil);
    private final WebFilterChain chain = mock(WebFilterChain.class);

    @ParameterizedTest
    @CsvSource({
            "POST, /api/v1/auth/login",
            "POST, /api/v1/auth/register",
            "GET, /actuator/health",
            "GET, /openapi/identity-service.json"
    })
    void forwardsPublicRequestsWithoutParsingAToken(HttpMethod method, String path) {
        var exchange = MockServerWebExchange.from(MockServerHttpRequest.method(method, path));
        when(chain.filter(exchange)).thenReturn(Mono.empty());

        filter.filter(exchange, chain).block();

        verifyNoInteractions(jwtUtil);
        verify(chain).filter(exchange);
    }

    @ParameterizedTest
    @CsvSource({
            "GET, /api/v1/auth/login",
            "POST, /api/v1/auth/login/other",
            "OPTIONS, /api/v1/treasury",
            "GET, /api/v1"
    })
    void challengesProtectedRequestsWithoutBearerCredentials(HttpMethod method, String path) {
        var exchange = MockServerWebExchange.from(MockServerHttpRequest.method(method, path));

        filter.filter(exchange, chain).block();

        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(exchange.getResponse().getHeaders().getFirst(HttpHeaders.WWW_AUTHENTICATE)).isEqualTo("Bearer");
        verifyNoInteractions(jwtUtil, chain);
    }

    @Test
    void rejectsAmbiguousAuthorizationHeaders() {
        var exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/api/v1/treasury")
                .header(HttpHeaders.AUTHORIZATION, "Bearer first", "Bearer second"));

        filter.filter(exchange, chain).block();

        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        verifyNoInteractions(jwtUtil, chain);
    }

    @Test
    void rejectsAuthenticationSchemesOtherThanBearer() {
        var exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/api/v1/treasury")
                .header(HttpHeaders.AUTHORIZATION, "Basic ZmFrZQ=="));

        filter.filter(exchange, chain).block();

        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        verifyNoInteractions(jwtUtil, chain);
    }

    @Test
    void challengesMalformedBearerToken() {
        var exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/api/v1/treasury")
                .header(HttpHeaders.AUTHORIZATION, "Bearer invalid-token"));
        when(jwtUtil.parse("invalid-token")).thenThrow(new MalformedJwtException("Invalid JWT"));

        filter.filter(exchange, chain).block();

        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        verifyNoInteractions(chain);
    }

    @Test
    void forwardsVerifiedTokenWithoutRewritingTheHeader() {
        var exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/api/v1/transfers/me")
                .header(HttpHeaders.AUTHORIZATION, "Bearer verified-token"));
        when(chain.filter(exchange)).thenReturn(Mono.empty());

        filter.filter(exchange, chain).block();

        verify(jwtUtil).parse("verified-token");
        verify(chain).filter(exchange);
        assertThat(exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION))
                .isEqualTo("Bearer verified-token");
    }
}
