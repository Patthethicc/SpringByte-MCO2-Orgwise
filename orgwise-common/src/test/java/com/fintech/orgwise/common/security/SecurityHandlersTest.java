package com.fintech.orgwise.common.security;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;

class SecurityHandlersTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void entryPointWritesAJson401() throws Exception {
        var response = new MockHttpServletResponse();
        var request = new MockHttpServletRequest("GET", "/api/v1/officers/me");

        new CustomAuthenticationEntryPoint(mapper).commence(request, response, new BadCredentialsException("x"));

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentType()).contains("application/json");
        assertThat(response.getContentAsString()).contains("\"status\":401").contains("Authentication required");
    }

    @Test
    void accessDeniedHandlerWritesAJson403() throws Exception {
        var response = new MockHttpServletResponse();
        var request = new MockHttpServletRequest("GET", "/api/v1/admin/officers");

        new CustomAccessDeniedHandler(mapper).handle(request, response, new AccessDeniedException("denied"));

        assertThat(response.getStatus()).isEqualTo(403);
        assertThat(response.getContentAsString()).contains("\"status\":403").contains("permission");
    }

    @Test
    void writeIncludesTheRequestPath() throws Exception {
        var response = new MockHttpServletResponse();
        var request = new MockHttpServletRequest("POST", "/api/v1/auth/login");

        CustomAuthenticationEntryPoint.write(mapper, response, request, org.springframework.http.HttpStatus.UNAUTHORIZED,
                "nope");

        assertThat(response.getContentAsString()).contains("\"path\":\"/api/v1/auth/login\"").contains("nope");
    }
}
