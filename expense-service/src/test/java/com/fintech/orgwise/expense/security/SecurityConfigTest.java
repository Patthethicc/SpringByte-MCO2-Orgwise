package com.fintech.orgwise.expense.security;

import com.fintech.orgwise.common.security.JwtFilter;
import com.fintech.orgwise.expense.client.*;
import com.fintech.orgwise.expense.client.dto.*;
import com.fintech.orgwise.expense.dto.*;
import com.fintech.orgwise.expense.entity.*;
import com.fintech.orgwise.expense.exception.*;
import com.fintech.orgwise.expense.repository.*;
import com.fintech.orgwise.expense.security.*;
import com.fintech.orgwise.expense.service.*;
import com.fintech.orgwise.expense.support.Fixtures;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import java.math.BigDecimal;
import java.util.*;
import static com.fintech.orgwise.expense.support.Fixtures.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@org.springframework.boot.test.context.SpringBootTest
@org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
class SecurityConfigTest {
    @org.springframework.beans.factory.annotation.Autowired org.springframework.test.web.servlet.MockMvc mvc;
    @org.springframework.beans.factory.annotation.Autowired org.springframework.security.core.userdetails.UserDetailsService users;

    @org.springframework.beans.factory.annotation.Autowired
    org.springframework.boot.web.servlet.FilterRegistrationBean<com.fintech.orgwise.common.security.JwtFilter> applicationRegistration;

    @ParameterizedTest(name = "public {0}")
    @ValueSource(strings = {"/actuator/health", "/v3/api-docs/swagger-config", "/v3/api-docs"})
    void publicPathsNeedNoToken(String path) throws Exception {
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(path))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk());
    }

    @ParameterizedTest(name = "rejects header [{0}] with JSON 401")
    @ValueSource(strings = {"", "Basic abc", "Bearer nonsense"})
    void protectedPathsReturnJson401(String header) throws Exception {
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/v1/expenses")
                        .header("Authorization", header))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isUnauthorized())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.status").value(401));
    }

    @ParameterizedTest(name = "wrong role {0} gets JSON 403")
    @ValueSource(strings = {"ADMIN", "ASSOCIATE", "PRESIDENT"})
    void wrongRoleReturnsJson403(String role) throws Exception {
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .get("/api/v1/internal/expenses/1").header("Authorization", bearer("u", role, 1L)))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isForbidden())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.message").exists());
    }

    @ParameterizedTest(name = "no built-in user {0}")
    @ValueSource(strings = {"user", "admin", "root"})
    void noUsersExist(String name) {
        assertThrows(org.springframework.security.core.userdetails.UsernameNotFoundException.class,
                () -> users.loadUserByUsername(name));
    }

    @Test
    void jwtFilterRegistrationDisablesTheServletCopy() {
        assertFalse(new SecurityConfig().jwtFilterRegistration(mock(JwtFilter.class)).isEnabled());
    }

    @Test
    void jwtFilterRegistrationWrapsTheGivenFilter() {
        JwtFilter filter = mock(JwtFilter.class);
        assertSame(filter, new SecurityConfig().jwtFilterRegistration(filter).getFilter());
    }

    @Test
    void jwtFilterRegistrationInTheRunningAppIsDisabled() {
        assertFalse(applicationRegistration.isEnabled());
    }
}
