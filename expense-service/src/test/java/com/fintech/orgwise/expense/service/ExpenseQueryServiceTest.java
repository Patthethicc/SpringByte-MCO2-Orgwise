package com.fintech.orgwise.expense.service;

import com.fintech.orgwise.common.exception.ResourceNotFoundException;
import com.fintech.orgwise.common.security.JwtPrincipal;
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
class ExpenseQueryServiceTest {
    @Mock ExpenseRepository expenses;

    ExpenseQueryService service() {
        return new ExpenseQueryService(expenses);
    }

    @ParameterizedTest(name = "search as {0} queues {1}, owner {2}")
    @CsvSource({"ASSOCIATE,APPROVED,me", "FINANCE_HEAD,PENDING_FINANCE_APPROVAL,bob",
            "OPERATIONS_HEAD,PENDING_OPERATIONS_APPROVAL,bob", "PRESIDENT,PENDING_PRESIDENT_APPROVAL,bob"})
    void searchScopesByRole(String role, ExpenseStatus status, String owner) {
        when(expenses.search(any(), any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(org.springframework.data.domain.Page.empty());
        service().search(new JwtPrincipal(1L, "me", role), 0, 10, null, null, "bob", ExpenseStatus.APPROVED,
                null, null, null);
        verify(expenses).search(eq(owner), isNull(), isNull(), eq(status), isNull(), isNull(), isNull(), any());
    }

    @ParameterizedTest(name = "search rejects page={0} size={1}")
    @CsvSource({"-1,10", "0,0", "0,101"})
    void searchRejectsBadPaging(int page, int size) {
        assertThrows(IllegalArgumentException.class, () -> service().search(ANA, page, size, null, null, null, null, null, null, null));
    }

    @Test
    void searchRejectsReversedDatesAndAdmin() {
        var today = java.time.LocalDate.now();
        assertThrows(IllegalArgumentException.class, () -> service().search(ANA, 0, 1, null, null, null, null, null,
                today, today.minusDays(1)));
        assertThrows(AccessDeniedException.class, () -> service().search(new JwtPrincipal(1L, "a", "ADMIN"), 0, 1,
                null, null, null, null, null, null, null));
    }

    @ParameterizedTest(name = "totals when each sum is {0}")
    @ValueSource(strings = {"0", "10", "999.99"})
    void totalsMapsSums(String value) {
        BigDecimal v = money(value);
        when(expenses.sumAllRequested()).thenReturn(v);
        when(expenses.sumByStatuses(any())).thenReturn(v);
        when(expenses.sumByType(any())).thenReturn(v);
        when(expenses.sumByLevel(any())).thenReturn(v);
        assertEquals(new ExpenseAggregateDTO(v, v, v, v, v, v, v), service().totals());
    }

    @ParameterizedTest(name = "event totals, reserved and exists for event {0}")
    @ValueSource(longs = {1, 2, 3})
    void eventReads(long id) {
        BigDecimal v = BigDecimal.valueOf(id);
        when(expenses.sumBudgetReservedByEvent(id, null)).thenReturn(v);
        when(expenses.sumRequestedByEvent(id)).thenReturn(v);
        when(expenses.sumByEventAndStatuses(eq(id), any())).thenReturn(v);
        when(expenses.existsByEventId(id)).thenReturn(id > 1);
        assertEquals(new EventExpenseAggregateDTO(id, v, v, v, v), service().eventTotals(id));
        assertEquals(v, service().reserved(id));
        assertEquals(id > 1, service().existsForEvent(id));
    }

    @ParameterizedTest(name = "snapshot and list for {0}")
    @EnumSource(value = ExpenseStatus.class, names = {"APPROVED", "DISBURSED", "REJECTED"})
    void snapshots(ExpenseStatus status) {
        ExpenseRequest e = expense(ExpenseType.REIMBURSEMENT, status, "1");
        when(expenses.findById(8L)).thenReturn(Optional.of(e));
        when(expenses.findByStatusOrderByCreatedAtAsc(status)).thenReturn(List.of(e));
        assertEquals("Venue", service().snapshot(8L).title());
        assertEquals(status, service().snapshotsByStatus(status).get(0).status());
        assertThrows(ResourceNotFoundException.class, () -> service().snapshot(9L));
    }
}
