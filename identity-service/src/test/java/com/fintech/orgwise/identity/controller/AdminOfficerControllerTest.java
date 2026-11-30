package com.fintech.orgwise.identity.controller;

import com.fintech.orgwise.common.dto.PageResponseDTO;
import com.fintech.orgwise.identity.dto.OfficerDTO;
import com.fintech.orgwise.identity.entity.Role;
import com.fintech.orgwise.identity.service.OfficerService;
import com.fintech.orgwise.identity.support.Fixtures;
import com.fintech.orgwise.identity.support.TestTokens;
import com.fintech.orgwise.identity.support.WebSliceTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AdminOfficerController.class)
@WebSliceTest
class AdminOfficerControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private OfficerService officerService;

    private static PageResponseDTO<OfficerDTO> page() {
        return new PageResponseDTO<>(List.of(Fixtures.dto(7L, "ana", Role.ASSOCIATE)), 0, 20, 1, 1);
    }

    @Test
    void listReturnsAPageForAnAdmin() throws Exception {
        when(officerService.list(eq("ana"), eq(Role.ASSOCIATE), eq(true), any(Pageable.class))).thenReturn(page());

        mockMvc.perform(get("/api/v1/admin/officers?search=ana&role=associate&active=true")
                        .header("Authorization", TestTokens.admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].username").value("ana"))
                .andExpect(jsonPath("$.data.totalElements").value(1));
    }

    @Test
    void listRejectsAnAssociate() throws Exception {
        mockMvc.perform(get("/api/v1/admin/officers").header("Authorization", TestTokens.associate()))
                .andExpect(status().isForbidden());
    }

    @Test
    void listRequiresAToken() throws Exception {
        mockMvc.perform(get("/api/v1/admin/officers"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void listRejectsAnUnknownRoleFilter() throws Exception {
        mockMvc.perform(get("/api/v1/admin/officers?role=wizard").header("Authorization", TestTokens.admin()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Unknown role: wizard"));
    }

    @Test
    void getReturnsOneOfficer() throws Exception {
        when(officerService.getById(7L)).thenReturn(Fixtures.dto(7L, "ana", Role.ASSOCIATE));

        mockMvc.perform(get("/api/v1/admin/officers/7").header("Authorization", TestTokens.admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(7));
    }

    @Test
    void createReturns201() throws Exception {
        when(officerService.create(any())).thenReturn(Fixtures.dto(8L, "finance", Role.FINANCE_HEAD));

        mockMvc.perform(post("/api/v1/admin/officers")
                        .header("Authorization", TestTokens.admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"finance\",\"password\":\"Password1!\","
                                + "\"fullName\":\"Finance Head\",\"email\":\"finance@example.com\","
                                + "\"role\":\"FINANCE_HEAD\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.role").value("FINANCE_HEAD"));
    }

    @Test
    void createRejectsMissingFields() throws Exception {
        mockMvc.perform(post("/api/v1/admin/officers")
                        .header("Authorization", TestTokens.admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.username").exists())
                .andExpect(jsonPath("$.details.role").exists());
    }

    @Test
    void changeRoleUsesTheAdminIdentity() throws Exception {
        when(officerService.changeRole(7L, Role.FINANCE_HEAD, "admin"))
                .thenReturn(Fixtures.dto(7L, "ana", Role.FINANCE_HEAD));

        mockMvc.perform(patch("/api/v1/admin/officers/7/role")
                        .header("Authorization", TestTokens.admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"FINANCE_HEAD\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Role updated"))
                .andExpect(jsonPath("$.data.role").value("FINANCE_HEAD"));
    }

    @Test
    void changeStatusDeactivates() throws Exception {
        when(officerService.setActive(7L, false, "admin"))
                .thenReturn(new OfficerDTO(7L, "ana", "Ana Reyes", "ana@example.com", Role.ASSOCIATE,
                        false, null, null));

        mockMvc.perform(patch("/api/v1/admin/officers/7/status")
                        .header("Authorization", TestTokens.admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"active\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Officer deactivated"))
                .andExpect(jsonPath("$.data.active").value(false));
    }
}
