package com.fintech.orgwise.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.profiles.active=native",
        "spring.cloud.config.server.native.search-locations=file:src/test/resources/config-repo-test"
})
@AutoConfigureMockMvc
class ConfigServerApplicationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void servesSharedConfigurationToEveryService() throws Exception {
        mockMvc.perform(get("/application/default"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("shared-value")));
    }

    @Test
    void servesIdentityServiceSpecificConfiguration() throws Exception {
        mockMvc.perform(get("/identity-service/default"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("identity-service"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("identity-value")));
    }

    @Test
    void reportsHealthyForTheComposeHealthcheck() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }
}
