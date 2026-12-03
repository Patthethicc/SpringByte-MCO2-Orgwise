package com.fintech.orgwise.gateway;

import com.fintech.orgwise.common.security.JwtUtil;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Import;

/** Starts the reactive edge service and imports the shared token verifier. */
@SpringBootApplication
@Import(JwtUtil.class)
public class ApiGatewayApplication {

    /**
     * Starts the gateway and binds its HTTP listener if the configuration is valid.
     *
     * <p><b>Precondition:</b> The Config Server and Eureka are reachable or optional, and
     * jwt.secret is configured.</p>
     * <p><b>Postcondition:</b> The gateway is listening on its HTTP port with the public routes and
     * filters registered.</p>
     *
     * @param args Spring Boot command-line arguments
     */
    public static void main(String[] args) {
        SpringApplication.run(ApiGatewayApplication.class, args);
    }
}
