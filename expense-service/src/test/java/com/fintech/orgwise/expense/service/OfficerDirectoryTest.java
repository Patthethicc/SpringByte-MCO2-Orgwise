package com.fintech.orgwise.expense.service;

import com.fintech.orgwise.common.exception.ResourceNotFoundException;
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

@ExtendWith(MockitoExtension.class)
class OfficerDirectoryTest {
    @Mock IdentityClient identity;

    String run() {
        return new OfficerDirectory(identity).requireActive(ANA, "ASSOCIATE", "denied");
    }

    @ParameterizedTest(name = "requireActive full name [{0}] -> {1}")
    @CsvSource(value = {"Ana Reyes|Ana Reyes", "''|ana", "NULL|ana"}, delimiter = '|', nullValues = "NULL")
    void requireActiveReturnsDisplayName(String full, String expected) {
        when(identity.getOfficer("ana")).thenReturn(new OfficerSummaryDTO(7L, "ana", full, "ROLE_ASSOCIATE", true));
        assertEquals(expected, run());
    }

    @Test
    void requireActiveFallsBackToJwtDuringOutage() {
        assertEquals("ana", run());
    }

    @Test
    void requireActiveRejectsInactiveOfficer() {
        when(identity.getOfficer("ana")).thenReturn(new OfficerSummaryDTO(7L, "ana", "A", "ASSOCIATE", false));
        assertThrows(ResourceNotFoundException.class, this::run);
    }

    @ParameterizedTest(name = "requireActive rejects stored role {0}")
    @CsvSource(value = {"FINANCE_HEAD", "ADMIN", "NULL"}, nullValues = "NULL")
    void requireActiveRejectsChangedRole(String role) {
        when(identity.getOfficer("ana")).thenReturn(new OfficerSummaryDTO(7L, "ana", "A", role, true));
        assertEquals("denied", assertThrows(AccessDeniedException.class, this::run).getMessage());
    }

    @Test
    void requireActiveRejectsWrongTokenRoleWithoutCallingIdentity() {
        assertThrows(AccessDeniedException.class, () -> new OfficerDirectory(identity).requireActive(FINANCE, "ASSOCIATE", "no"));
        verifyNoInteractions(identity);
    }
}
