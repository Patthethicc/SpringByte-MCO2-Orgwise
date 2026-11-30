package com.fintech.orgwise.identity.controller;

import com.fintech.orgwise.common.exception.ResourceNotFoundException;
import com.fintech.orgwise.identity.entity.Role;
import com.fintech.orgwise.identity.service.OfficerService;
import com.fintech.orgwise.identity.support.Fixtures;
import com.fintech.orgwise.identity.support.TestTokens;
import com.fintech.orgwise.identity.support.WebSliceTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(InternalOfficerController.class)
@WebSliceTest
class InternalOfficerControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private OfficerService officerService;

    @Test
    void byUsernameReturnsRawOfficerJson() throws Exception {
        when(officerService.getByUsername("ana")).thenReturn(Fixtures.dto(7L, "ana", Role.ASSOCIATE));

        mockMvc.perform(get("/api/v1/internal/officers/ana").header("Authorization", TestTokens.associate()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.username").value("ana"))
                .andExpect(jsonPath("$.success").doesNotExist());
    }

    @Test
    void byIdReturnsRawOfficerJson() throws Exception {
        when(officerService.getById(7L)).thenReturn(Fixtures.dto(7L, "ana", Role.ASSOCIATE));

        mockMvc.perform(get("/api/v1/internal/officers/by-id/7").header("Authorization", TestTokens.associate()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(7));
    }

    @Test
    void internalEndpointsRequireAToken() throws Exception {
        mockMvc.perform(get("/api/v1/internal/officers/ana"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void anUnknownOfficerIs404() throws Exception {
        when(officerService.getByUsername("ghost"))
                .thenThrow(new ResourceNotFoundException("Officer 'ghost' not found"));

        mockMvc.perform(get("/api/v1/internal/officers/ghost").header("Authorization", TestTokens.associate()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Officer 'ghost' not found"));
    }
}
