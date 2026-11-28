package com.fintech.orgwise.identity.controller;

import com.fintech.orgwise.identity.dto.LoginRequestDTO;
import com.fintech.orgwise.identity.dto.LoginResponseDTO;
import com.fintech.orgwise.identity.dto.RegisterRequestDTO;
import com.fintech.orgwise.identity.entity.Role;
import com.fintech.orgwise.identity.service.AuthService;
import com.fintech.orgwise.identity.support.Fixtures;
import com.fintech.orgwise.identity.support.TestTokens;
import com.fintech.orgwise.identity.support.WebSliceTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AuthController.class)
@WebSliceTest
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthService authService;

    private static LoginResponseDTO loginResponse() {
        return new LoginResponseDTO("jwt-token", "Bearer", 3600, Fixtures.dto(7L, "ana", Role.ASSOCIATE));
    }

    @Test
    void loginReturnsTheTokenEnvelope() throws Exception {
        when(authService.login(any(LoginRequestDTO.class))).thenReturn(loginResponse());

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"ana\",\"password\":\"Password1!\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.token").value("jwt-token"))
                .andExpect(jsonPath("$.data.officer.username").value("ana"));
    }

    @Test
    void loginRejectsAnEmptyBody() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.details.username").exists())
                .andExpect(jsonPath("$.details.password").exists());
    }

    @Test
    void loginRejectsMalformedJson() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{not-json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Malformed JSON request body"));
    }

    @Test
    void registerReturns201AndTheToken() throws Exception {
        when(authService.register(any(RegisterRequestDTO.class))).thenReturn(loginResponse());

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"ana\",\"password\":\"Password1!\","
                                + "\"fullName\":\"Ana Reyes\",\"email\":\"ana@example.com\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.token").value("jwt-token"));
    }

    @Test
    void registerRejectsAnInvalidEmail() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"ana\",\"password\":\"Password1!\","
                                + "\"fullName\":\"Ana Reyes\",\"email\":\"not-an-email\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.email").exists());
    }

    @Test
    void meReturnsTheSignedInOfficer() throws Exception {
        when(authService.current("ana")).thenReturn(Fixtures.dto(7L, "ana", Role.ASSOCIATE));

        mockMvc.perform(get("/api/v1/auth/me").header("Authorization", TestTokens.associate()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(7))
                .andExpect(jsonPath("$.data.username").value("ana"));
    }

    @Test
    void meRequiresAToken() throws Exception {
        mockMvc.perform(get("/api/v1/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }
}
