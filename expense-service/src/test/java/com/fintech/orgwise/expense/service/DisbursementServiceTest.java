package com.fintech.orgwise.expense.service;

import com.fintech.orgwise.common.exception.ServiceUnavailableException;
import com.fintech.orgwise.common.exception.ResourceNotFoundException;
import com.fintech.orgwise.common.exception.BusinessRuleException;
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
class DisbursementServiceTest {
    @Mock ExpenseRepository expenses;
    @Mock RetiredTransferRepository retired;
    @Mock EventClient events;
    @Mock EventBudgetGuard budgets;

    DisbursementService service() {
        return new DisbursementService(expenses, retired, events, budgets);
    }

    ExpenseRequest stored(ExpenseType type, ExpenseStatus status, String reference) {
        ExpenseRequest e = expense(type, status, "100.00");
        e.transferReference = reference;
        when(expenses.lockById(8L)).thenReturn(Optional.of(e));
        return e;
    }

    static DisbursementCommandDTO command(String reference, String amount) {
        return new DisbursementCommandDTO(reference, money(amount), 2L, "finance");
    }

    @Test
    void disburseMarksApprovedReimbursement() {
        stored(ExpenseType.REIMBURSEMENT, ExpenseStatus.APPROVED, null);
        var result = service().disburse(8L, command("r1", "100"));
        assertEquals(ExpenseStatus.DISBURSED, result.status());
        assertEquals("r1", result.transferReference());
        verifyNoInteractions(events);
    }

    @Test
    void disburseIsIdempotentForSameReference() {
        stored(ExpenseType.REIMBURSEMENT, ExpenseStatus.DISBURSED, "r1");
        assertEquals("r1", service().disburse(8L, command("r1", "100")).transferReference());
    }

    @Test
    void disburseRejectsSecondReference() {
        stored(ExpenseType.REIMBURSEMENT, ExpenseStatus.DISBURSED, "r1");
        assertThrows(BusinessRuleException.class, () -> service().disburse(8L, command("r2", "100")));
    }

    @Test
    void disburseRejectsRetiredReference() {
        ExpenseRequest e = stored(ExpenseType.REIMBURSEMENT, ExpenseStatus.APPROVED, null);
        when(retired.existsById("r1")).thenReturn(true);
        assertThrows(BusinessRuleException.class, () -> service().disburse(8L, command("r1", "100")));
        assertEquals(ExpenseStatus.APPROVED, e.status);
    }

    @ParameterizedTest(name = "disburse rejects {0}")
    @EnumSource(value = ExpenseStatus.class, names = {"DRAFT", "PENDING_PRESIDENT_APPROVAL", "REJECTED"})
    void disburseRequiresApproval(ExpenseStatus status) {
        stored(ExpenseType.REIMBURSEMENT, status, null);
        assertThrows(BusinessRuleException.class, () -> service().disburse(8L, command("r1", "100")));
    }

    @Test
    void disburseRejectsDifferentAmount() {
        stored(ExpenseType.REIMBURSEMENT, ExpenseStatus.APPROVED, null);
        assertThrows(BusinessRuleException.class, () -> service().disburse(8L, command("r1", "99.99")));
    }

    @ParameterizedTest(name = "disburse planned={0} reserved={1} allowed={2}")
    @CsvSource({"500,400,true", "500,500,true", "500,500.01,false"})
    void disburseKeepsTheFinalBudgetCheck(String planned, String reserved, boolean allowed) {
        ExpenseRequest e = stored(ExpenseType.EVENT_EXPENSE, ExpenseStatus.APPROVED, null);
        when(events.getEvent(3L)).thenReturn(new EventBudgetDTO(3L, "F", money(planned)));
        when(expenses.sumBudgetReservedByEvent(3L, null)).thenReturn(money(reserved));
        if (allowed) {
            service().disburse(8L, command("r1", "100"));
        } else {
            assertThrows(BusinessRuleException.class, () -> service().disburse(8L, command("r1", "100")));
        }
        assertEquals(allowed ? ExpenseStatus.DISBURSED : ExpenseStatus.APPROVED, e.status);
    }

    @Test
    void disburseChangesNothingWhenEventServiceIsDown() {
        ExpenseRequest e = stored(ExpenseType.EVENT_EXPENSE, ExpenseStatus.APPROVED, null);
        when(events.getEvent(3L)).thenThrow(new ServiceUnavailableException("down"));
        assertThrows(ServiceUnavailableException.class, () -> service().disburse(8L, command("r1", "100")));
        assertEquals(ExpenseStatus.APPROVED, e.status);
    }

    @Test
    void revertUndoesItsOwnDisbursementAndRetiresReference() {
        stored(ExpenseType.REIMBURSEMENT, ExpenseStatus.DISBURSED, "r1");
        var result = service().revert(8L, command("r1", "100"));
        assertEquals(ExpenseStatus.APPROVED, result.status());
        assertNull(result.transferReference());
        verify(retired).save(any());
    }

    @Test
    void revertIgnoresAnotherReferenceButStillRetiresIt() {
        stored(ExpenseType.REIMBURSEMENT, ExpenseStatus.DISBURSED, "r1");
        assertEquals(ExpenseStatus.DISBURSED, service().revert(8L, command("r2", "100")).status());
        verify(retired).save(any());
    }

    @Test
    void revertIsANoOpWhenRepeated() {
        stored(ExpenseType.REIMBURSEMENT, ExpenseStatus.APPROVED, null);
        when(retired.existsById("r1")).thenReturn(true);
        assertEquals(ExpenseStatus.APPROVED, service().revert(8L, command("r1", "100")).status());
        verify(retired, never()).save(any());
    }

    @Test
    void disburseAndRevertRejectUnknownExpense() {
        assertThrows(ResourceNotFoundException.class, () -> service().disburse(1L, command("r", "1")));
        assertThrows(ResourceNotFoundException.class, () -> service().revert(1L, command("r", "1")));
    }
}
