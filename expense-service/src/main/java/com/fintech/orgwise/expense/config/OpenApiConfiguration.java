package com.fintech.orgwise.expense.config;

import io.swagger.v3.oas.models.*;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.*;
import org.springframework.context.annotation.*;

/** Swagger metadata with bearer authentication. */
@Configuration
public class OpenApiConfiguration {

    /**
     * Describes the expense API for Swagger, with JWT bearer authentication on every operation.
     *
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> Returns new OpenAPI metadata; no state changes.</p>
     *
     * @return the API description
     */
    @Bean
    public OpenAPI expenseOpenApi() {
        return new OpenAPI()
                .info(new Info().title("Orgwise Expense Service").version("v1"))
                .components(new Components().addSecuritySchemes("bearerAuth",
                        new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"));
    }
}
