package com.fintech.orgwise.identity.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** OpenAPI metadata for identity-service, collected into the gateway's Swagger UI. */
@Configuration
public class OpenApiConfiguration {

    private static final String BEARER = "bearerAuth";

    /**
     * Describes the identity API for Swagger, with JWT bearer authentication on every operation.
     *
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> Returns new OpenAPI metadata; no state changes.</p>
     *
     * @return API description with JWT bearer authentication
     */
    @Bean
    public OpenAPI identityOpenApi() {
        return new OpenAPI()
                .info(new Info().title("Orgwise Identity Service API")
                        .description("Officer registration, login, roles and internal officer lookups")
                        .version("v1"))
                .components(new Components().addSecuritySchemes(BEARER, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList(BEARER));
    }
}
