package com.fintech.orgwise.identity;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Identity &amp; Access service: officer accounts, roles and JWT issuance.
 *
 * <p>The component scan deliberately includes {@code com.fintech.orgwise.common} so the shared
 * JWT filter, JSON security handlers and exception-handling base are picked up without copying
 * them into this module.</p>
 */
@SpringBootApplication(scanBasePackages = {"com.fintech.orgwise.identity", "com.fintech.orgwise.common"})
public class IdentityServiceApplication {

    /**
     * Starts identity-service on port 8081 by default.
     *
     * <p><b>Precondition:</b> MySQL schema orgwise_identity is reachable with the identity user;
     * jwt.secret is configured.</p>
     * <p><b>Postcondition:</b> identity-service is listening, registered with Eureka, and the admin
     * bootstrap has run.</p>
     *
     * @param args command-line arguments
     */
    public static void main(String[] args) {
        SpringApplication.run(IdentityServiceApplication.class, args);
    }
}
