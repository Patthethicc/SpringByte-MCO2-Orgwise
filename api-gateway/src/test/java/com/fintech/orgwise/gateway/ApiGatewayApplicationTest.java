package com.fintech.orgwise.gateway;

import com.fintech.orgwise.common.security.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.reactive.server.WebTestClient;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "spring.cloud.config.enabled=false")
@ActiveProfiles("test")
class ApiGatewayApplicationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private JwtUtil jwtUtil;

    private WebTestClient client;

    @BeforeEach
    void connectToGateway() {
        client = WebTestClient.bindToServer().baseUrl("http://localhost:" + port).build();
    }

    @Test
    void healthIsPublicAndUp() {
        client.get().uri("/actuator/health").exchange()
                .expectStatus().isOk()
                .expectBody().jsonPath("$.status").isEqualTo("UP");
    }

    @Test
    void routeReturnsServiceUnavailableWithoutAnInstance() {
        client.get().uri("/api/v1/reports/summary")
                .headers(headers -> headers.setBearerAuth(jwtUtil.generateToken("finance", "FINANCE_HEAD", 3L)))
                .exchange()
                .expectStatus().isEqualTo(503);
    }

    @Test
    void documentationReturnsServiceUnavailableWithoutAnInstance() {
        client.get().uri("/openapi/reporting-service.json").exchange()
                .expectStatus().isEqualTo(503);
    }

    @Test
    void routeOutsideTheExplicitPublicPathsIsNotExposed() {
        client.get().uri("/api/v1/unknown")
                .headers(headers -> headers.setBearerAuth(jwtUtil.generateToken("finance", "FINANCE_HEAD", 3L)))
                .exchange()
                .expectStatus().isNotFound();
    }
}
