package com.fintech.orgwise.expense.security;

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
class AccountSecurityTest {
    @Mock ExpenseRepository expenses;

    @Test
    void isOwnRequestTrueForOwner() {
        when(expenses.existsByIdAndRequesterUsername(1L, "ana")).thenReturn(true);
        assertTrue(new AccountSecurity(expenses).isOwnRequest(1L, "ana"));
    }

    @Test
    void isOwnRequestFalseForStranger() {
        assertFalse(new AccountSecurity(expenses).isOwnRequest(1L, "bob"));
    }

    @Test
    void isOwnRequestFalseForNulls() {
        assertFalse(new AccountSecurity(expenses).isOwnRequest(null, "ana"));
        assertFalse(new AccountSecurity(expenses).isOwnRequest(1L, null));
        verifyNoInteractions(expenses);
    }
}
