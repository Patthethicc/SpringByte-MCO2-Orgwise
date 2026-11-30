package com.fintech.orgwise.event.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * OpenAPI metadata for the Events API.
 */
@Configuration
public class OpenApiConfiguration {

    @Bean
    OpenAPI eventApi() {
        return new OpenAPI()
            .info(new Info()
                .title("Orgwise Event Service")
                .version("v1")
                .description("Event lifecycle and planned budget API"));
    }
}