package com.fintech.orgwise.identity.controller;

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

@WebMvcTest(OfficerController.class)
@WebSliceTest
class OfficerControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private OfficerService officerService;

    @Test
    void meReturnsTheSignedInOfficer() throws Exception {
        when(officerService.me("ana")).thenReturn(Fixtures.dto(7L, "ana", Role.ASSOCIATE));

        mockMvc.perform(get("/api/v1/officers/me").header("Authorization", TestTokens.associate()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.username").value("ana"));
    }

    @Test
    void meRequiresAToken() throws Exception {
        mockMvc.perform(get("/api/v1/officers/me"))
                .andExpect(status().isUnauthorized());
    }
}
