package com.fintech.orgwise.expense.service;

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
class EventBudgetGuardTest {
    @Mock EventBudgetLockRepository locks;
    @Mock org.springframework.transaction.PlatformTransactionManager transactions;

    @Test
    void lockCreatesMissingRowThenLocksIt() {
        when(locks.lockByEventId(3L)).thenReturn(Optional.of(new EventBudgetLock(3L)));
        new EventBudgetGuard(locks, transactions).lock(3L);
        verify(locks).saveAndFlush(any());
    }

    @Test
    void lockReusesExistingRow() {
        when(locks.existsById(3L)).thenReturn(true);
        when(locks.lockByEventId(3L)).thenReturn(Optional.of(new EventBudgetLock(3L)));
        new EventBudgetGuard(locks, transactions).lock(3L);
        verify(locks, never()).saveAndFlush(any());
    }

    @Test
    void lockToleratesAnotherRequestCreatingTheRowFirst() {
        when(locks.saveAndFlush(any())).thenThrow(new org.springframework.dao.DataIntegrityViolationException("dup"));
        when(locks.lockByEventId(3L)).thenReturn(Optional.of(new EventBudgetLock(3L)));
        assertDoesNotThrow(() -> new EventBudgetGuard(locks, transactions).lock(3L));
    }

    @Test
    void lockFailsIfRowCannotBeLocked() {
        assertThrows(IllegalStateException.class, () -> new EventBudgetGuard(locks, transactions).lock(3L));
    }
}
