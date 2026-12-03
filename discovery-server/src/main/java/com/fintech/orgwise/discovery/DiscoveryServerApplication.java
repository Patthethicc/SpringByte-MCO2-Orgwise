package com.fintech.orgwise.discovery;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.netflix.eureka.server.EnableEurekaServer;

/** Central Eureka registry for Orgwise services. */
@SpringBootApplication
@EnableEurekaServer
public class DiscoveryServerApplication {

    /**
     * Starts the Eureka registry that every Orgwise service and the gateway register with.
     *
     * <p><b>Precondition:</b> Port 8761 is free; the Config Server is reachable or optional.</p>
     * <p><b>Postcondition:</b> The Eureka dashboard and registry endpoints are available on port
     * 8761.</p>
     *
     * @param args Spring Boot command-line arguments
     */
    public static void main(String[] args) {
        SpringApplication.run(DiscoveryServerApplication.class, args);
    }
}