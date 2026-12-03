package com.fintech.orgwise.reporting.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** OpenAPI metadata for reporting-service, collected into the gateway's Swagger UI. */
@Configuration
public class OpenApiConfiguration {

    private static final String BEARER = "bearerAuth";

    /**
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> Returns new OpenAPI metadata; no state changes.</p>
     *
     * @return API description with JWT bearer authentication
     */
    @Bean
    public OpenAPI reportingOpenApi() {
        return new OpenAPI()
                .info(new Info().title("Orgwise Reporting Service API")
                        .description("Organization and per-event financial summaries")
                        .version("v1"))
                .components(new Components().addSecuritySchemes(BEARER, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList(BEARER));
    }
}
