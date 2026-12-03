package com.fintech.orgwise.gateway.config;

import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Explicit inbound routes for Orgwise's public service APIs. */
@Configuration(proxyBeanMethods = false)
public class RouteConfiguration {

    /**
     * Builds the public routes. The load balancer resolves each service ID using discovery.
     * The path and query that reach the service are the ones received by the gateway.
     *
     * <p><b>Precondition:</b> builder is non-null; each target service is registered in Eureka.</p>
     * <p><b>Postcondition:</b> Each public /api/v1 prefix is routed to exactly one service through
     * the load balancer, with path and query unchanged.</p>
     *
     * @param builder gateway route builder supplied by Spring
     * @return public service routes
     */
    @Bean
    public RouteLocator publicApiRoutes(RouteLocatorBuilder builder) {
        return builder.routes()
                .route("identity-api", route -> route
                        .path("/api/v1/auth/**", "/api/v1/officers/**", "/api/v1/admin/officers/**")
                        .uri("lb://identity-service"))
                .route("event-api", route -> route
                        .path("/api/v1/events/**")
                        .uri("lb://event-service"))
                .route("expense-api", route -> route
                        .path("/api/v1/expenses/**")
                        .uri("lb://expense-service"))
                .route("treasury-api", route -> route
                        .path("/api/v1/treasury/**", "/api/v1/transfers/**")
                        .uri("lb://treasury-service"))
                .route("reporting-api", route -> route
                        .path("/api/v1/reports/**")
                        .uri("lb://reporting-service"))
                .build();
    }
}
