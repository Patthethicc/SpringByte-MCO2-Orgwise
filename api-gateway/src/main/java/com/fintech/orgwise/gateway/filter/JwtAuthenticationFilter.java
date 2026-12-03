package com.fintech.orgwise.gateway.filter;

import java.util.List;
import java.util.Set;

import com.fintech.orgwise.common.security.JwtUtil;
import io.jsonwebtoken.JwtException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import org.springframework.web.util.pattern.PathPattern;
import org.springframework.web.util.pattern.PathPatternParser;

import reactor.core.publisher.Mono;

/** Validates bearer tokens on API calls before the gateway selects an upstream. */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 2)
public class JwtAuthenticationFilter implements WebFilter {

    private static final String BEARER = "Bearer ";
    private static final PathPattern API_PATH = PathPatternParser.defaultInstance.parse("/api/v1/**");
    private static final Set<String> PUBLIC_AUTH_PATHS = Set.of("/api/v1/auth/login", "/api/v1/auth/register");

    private final JwtUtil jwtUtil;

    /**
     * Creates the filter with the same JWT verifier used by Identity.
     *
     * <p><b>Precondition:</b> jwtUtil is non-null and uses the same secret that Identity signs
     * with.</p>
     * <p><b>Postcondition:</b> The filter is ready to validate bearer tokens.</p>
     *
     * @param jwtUtil verifier initialized with the shared signing secret
     */
    public JwtAuthenticationFilter(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    /**
     * Requires one valid bearer token on API requests. Exact POST login and
     * registration paths, Swagger and actuator can proceed without one. CORS handles
     * browser preflights before this filter is reached.
     *
     * <p><b>Precondition:</b> exchange and chain are non-null; CORS preflights were already
     * handled.</p>
     * <p><b>Postcondition:</b> An API request continues only with exactly one valid bearer token,
     * or when it is a public login/registration POST or a non-API path; otherwise the response is
     * 401 with a Bearer challenge.</p>
     *
     * @param exchange current request and response
     * @param chain filters and handlers after JWT validation
     * @return completion of the chain or a 401 bearing an authentication challenge
     */
    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        var request = exchange.getRequest();
        var path = request.getPath().pathWithinApplication();
        boolean isPublicAuth = HttpMethod.POST.equals(request.getMethod()) && PUBLIC_AUTH_PATHS.contains(path.value());
        if (!API_PATH.matches(path) || isPublicAuth) {
            return chain.filter(exchange);
        }

        List<String> authorization = request.getHeaders().getOrEmpty(HttpHeaders.AUTHORIZATION);
        if (authorization.size() == 1 && authorization.get(0).startsWith(BEARER)) {
            try {
                jwtUtil.parse(authorization.get(0).substring(BEARER.length()).trim());
                return chain.filter(exchange);
            } catch (JwtException | IllegalArgumentException ignored) {
                // Return the same challenge for malformed, expired and untrusted tokens.
            }
        }

        exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
        exchange.getResponse().getHeaders().set(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
        return exchange.getResponse().setComplete();
    }
}
