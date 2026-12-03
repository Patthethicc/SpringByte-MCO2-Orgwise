package com.fintech.orgwise.gateway.config;

import java.util.LinkedHashSet;
import java.util.List;

import com.fintech.orgwise.gateway.filter.InternalPathBlockFilter;
import org.springdoc.core.properties.AbstractSwaggerUiConfigProperties.SwaggerUrl;
import org.springdoc.core.properties.SwaggerUiConfigProperties;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;

import reactor.core.publisher.Mono;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

/** Provides one Swagger UI with a public API document from each domain service. */
@Configuration(proxyBeanMethods = false)
public class OpenApiAggregationConfiguration {

    private static final List<String> DOCUMENTED_SERVICES = List.of(
            "identity-service", "event-service", "expense-service", "treasury-service", "reporting-service");

    /**
     * Registers discovery-backed routes for the five known documents and adds the
     * same URLs to Swagger UI when it is enabled.
     *
     * <p><b>Precondition:</b> builder is non-null; the five documented services are registered in
     * Eureka under their service IDs.</p>
     * <p><b>Postcondition:</b> GET /openapi/{service}.json proxies each service's /v3/api-docs, and
     * Swagger UI lists those URLs if present.</p>
     *
     * @param builder gateway route builder supplied by Spring
     * @param swaggerUi optional Swagger UI configuration
     * @return routes that serve the public portions of the downstream documents
     */
    @Bean
    public RouteLocator openApiRoutes(RouteLocatorBuilder builder, ObjectProvider<SwaggerUiConfigProperties> swaggerUi) {
        var routes = builder.routes();
        var urls = new LinkedHashSet<SwaggerUrl>();

        for (String service : DOCUMENTED_SERVICES) {
            String publicPath = "/openapi/" + service + ".json";
            urls.add(new SwaggerUrl(service, publicPath, service));
            routes.route(service + "-openapi", route -> route.path(publicPath)
                    .and().method(HttpMethod.GET)
                    .filters(filters -> filters.setPath("/v3/api-docs")
                            .modifyResponseBody(JsonNode.class, JsonNode.class,
                                    (exchange, document) -> publicDocument(document)))
                    .uri("lb://" + service));
        }

        swaggerUi.ifAvailable(properties -> properties.setUrls(urls));
        return routes.build();
    }

    /**
     * Removes internal operations and sets the gateway origin as the OpenAPI
     * server. Swagger then sends Try it out requests through the public routes.
     *
     * <p><b>Precondition:</b> document is the decoded downstream body; it may be null or a
     * non-OpenAPI error body.</p>
     * <p><b>Postcondition:</b> An OpenAPI document has no internal paths and its server is the
     * gateway origin; any other body is returned unchanged.</p>
     *
     * @param document decoded downstream body, which may be absent or an error document
     * @return the rewritten specification or the original response body
     */
    private Mono<JsonNode> publicDocument(JsonNode document) {
        if (document instanceof ObjectNode specification && specification.has("openapi")) {
            specification.putArray("servers").addObject().put("url", "/");
            if (specification.get("paths") instanceof ObjectNode paths) {
                paths.remove(paths.propertyNames().stream().filter(InternalPathBlockFilter::isInternalPath).toList());
            }
        }
        return Mono.justOrEmpty(document);
    }
}
