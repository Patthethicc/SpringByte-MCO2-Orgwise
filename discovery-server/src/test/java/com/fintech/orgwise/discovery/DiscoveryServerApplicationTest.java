package com.fintech.orgwise.discovery;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.netflix.eureka.server.EnableEurekaServer;

/** Verifies Eureka activation and the standalone registry configuration. */
class DiscoveryServerApplicationTest {

  @Test
  void applicationEnablesEurekaServer() {
    assertTrue(DiscoveryServerApplication.class.isAnnotationPresent(EnableEurekaServer.class));
  }

  @Test
  void registryDoesNotRegisterOrFetchItself() throws IOException {
    try (var in = getClass().getResourceAsStream("/application.yml")) {
      assertNotNull(in);
      String yaml = new String(in.readAllBytes(), StandardCharsets.UTF_8);
      assertTrue(yaml.contains("name: discovery-server"));
      assertTrue(yaml.contains("port: ${SERVER_PORT:8761}"));
      assertTrue(yaml.contains("register-with-eureka: false"));
      assertTrue(yaml.contains("fetch-registry: false"));
      assertTrue(yaml.contains("include: health,info"));
    }
  }
}
