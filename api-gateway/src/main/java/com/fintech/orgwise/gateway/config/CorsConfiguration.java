package com.fintech.orgwise.gateway.config;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.web.cors.reactive.CorsWebFilter;
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;

/** CORS policy for the SPA's public API calls, including unauthenticated preflights. */
@Configuration(proxyBeanMethods = false)
public class CorsConfiguration {

    /**
     * Creates a filter for API requests. Spring handles matching preflights before JWT
     * validation and rejects cross-origin requests outside the configured allowlist.
     *
     * <p><b>Precondition:</b> orgwise.gateway.cors.allowed-origins lists at least one absolute
     * origin.</p>
     * <p><b>Postcondition:</b> Only the listed origins may call {@code /api/v1/**} from a browser,
     * with the listed methods and headers.</p>
     *
     * @param allowedOrigins comma-separated list of SPA origins, including scheme and port
     * @return CORS filter limited to API paths
     */
    @Bean
    @Order(Ordered.HIGHEST_PRECEDENCE + 1)
    public CorsWebFilter apiCorsWebFilter(@Value("${orgwise.gateway.cors.allowed-origins}") List<String> allowedOrigins) {
        var cors = new org.springframework.web.cors.CorsConfiguration();
        cors.setAllowedOrigins(allowedOrigins);
        cors.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        cors.setAllowedHeaders(List.of(HttpHeaders.AUTHORIZATION, HttpHeaders.CONTENT_TYPE, HttpHeaders.ACCEPT));

        var source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/v1/**", cors);
        return new CorsWebFilter(source);
    }
}
