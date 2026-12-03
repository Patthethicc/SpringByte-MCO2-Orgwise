package com.fintech.orgwise.event.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * OpenAPI metadata for the Events API.
 */
@Configuration
public class OpenApiConfiguration {

    private static final String BEARER = "bearerAuth";

    /**
     * Describes the Events API for Swagger, with JWT bearer authentication on every operation.
     *
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> Returns new OpenAPI metadata; no state changes.</p>
     *
     * @return the OpenAPI metadata
     */
    @Bean
    public OpenAPI eventApi() {
        return new OpenAPI()
            .info(new Info()
                .title("Orgwise Event Service")
                .version("v1")
                .description("Event lifecycle and planned budget API"))
            .components(new Components().addSecuritySchemes(BEARER, new SecurityScheme()
                .type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
            .addSecurityItem(new SecurityRequirement().addList(BEARER));
    }
}
