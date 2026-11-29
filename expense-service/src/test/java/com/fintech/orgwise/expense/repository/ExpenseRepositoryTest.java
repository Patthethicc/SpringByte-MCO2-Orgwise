package com.fintech.orgwise.expense.repository;

import org.junit.jupiter.api.Test;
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

@org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest
class ExpenseRepositoryTest {
    @org.springframework.beans.factory.annotation.Autowired ExpenseRepository expenses;

    ExpenseRequest save(ExpenseType type, ExpenseStatus status, String amount) {
        return expenses.saveAndFlush(expense(type, status, amount));
    }

    @ParameterizedTest(name = "ownership, existence and lock for PHP {0}")
    @ValueSource(strings = {"1.00", "2.50", "9000.00"})
    void ownershipAndLock(String amount) {
        Long id = save(ExpenseType.EVENT_EXPENSE, ExpenseStatus.DRAFT, amount).id;
        assertTrue(expenses.findByIdAndRequesterUsername(id, "ana").isPresent());
        assertTrue(expenses.findByIdAndRequesterUsername(id, "bob").isEmpty());
        assertTrue(expenses.existsByIdAndRequesterUsername(id, "ana"));
        assertFalse(expenses.existsByIdAndRequesterUsername(id, "bob"));
        assertTrue(expenses.existsByEventId(3L));
        assertFalse(expenses.existsByEventId(4L));
        assertTrue(expenses.lockById(id).isPresent());
    }

    @ParameterizedTest(name = "reservation counts {0} unless rejected")
    @EnumSource(value = ExpenseStatus.class)
    void reservationRule(ExpenseStatus status) {
        ExpenseRequest e = save(ExpenseType.EVENT_EXPENSE, status, "100.00");
        save(ExpenseType.REIMBURSEMENT, ExpenseStatus.APPROVED, "7.00").eventId = 3L;
        expenses.flush();
        int expected = status == ExpenseStatus.REJECTED ? 0 : 100;
        assertEquals(0, expenses.sumBudgetReservedByEvent(3L, null).compareTo(BigDecimal.valueOf(expected)));
        assertEquals(0, expenses.sumBudgetReservedByEvent(3L, e.id).signum());
    }

    @ParameterizedTest(name = "sums with unit {0}")
    @ValueSource(ints = {1, 10, 100})
    void sums(int unit) {
        assertEquals(0, expenses.sumAllRequested().signum());
        save(ExpenseType.EVENT_EXPENSE, ExpenseStatus.APPROVED, unit + ".00");
        save(ExpenseType.REIMBURSEMENT, ExpenseStatus.DISBURSED, 2 * unit + ".00");
        check(3 * unit, expenses.sumAllRequested());
        check(unit, expenses.sumRequestedByEvent(3L));
        check(unit, expenses.sumByEventAndStatuses(3L, List.of(ExpenseStatus.APPROVED)));
        check(2 * unit, expenses.sumByStatuses(List.of(ExpenseStatus.DISBURSED)));
        check(2 * unit, expenses.sumByType(ExpenseType.REIMBURSEMENT));
        check(unit, expenses.sumByLevel(ExpenseLevel.MINOR));
        check(0, expenses.sumByLevel(ExpenseLevel.MAJOR));
    }

    static void check(int expected, BigDecimal actual) {
        assertEquals(0, actual.compareTo(BigDecimal.valueOf(expected)), actual.toString());
    }

    @ParameterizedTest(name = "search owner={0} status={1} -> {2}")
    @CsvSource(value = {"NULL,NULL,2", "ana,APPROVED,1", "bob,NULL,0"}, nullValues = "NULL")
    void searchFilters(String owner, ExpenseStatus status, long count) {
        save(ExpenseType.EVENT_EXPENSE, ExpenseStatus.APPROVED, "1.00");
        save(ExpenseType.REIMBURSEMENT, ExpenseStatus.DRAFT, "2.00");
        var page = org.springframework.data.domain.PageRequest.of(0, 10);
        assertEquals(count, expenses.search(owner, null, null, status, null, null, null, page).getTotalElements());
        var now = java.time.LocalDateTime.now();
        assertEquals(1, expenses.search(null, ExpenseType.EVENT_EXPENSE, 3L, null, ExpenseLevel.MINOR,
                now.minusDays(1), now.plusDays(1), page).getTotalElements());
        assertEquals(1, expenses.findByStatusOrderByCreatedAtAsc(ExpenseStatus.DRAFT).size());
    }

    @Test
    void findByStatusReturnsOldestFirst() throws InterruptedException {
        Long first = save(ExpenseType.REIMBURSEMENT, ExpenseStatus.APPROVED, "2.00").id;
        Thread.sleep(5);
        Long second = save(ExpenseType.REIMBURSEMENT, ExpenseStatus.APPROVED, "1.00").id;
        assertEquals(List.of(first, second), expenses.findByStatusOrderByCreatedAtAsc(ExpenseStatus.APPROVED)
                .stream().map(e -> e.id).toList());
    }

    @Test
    void findByStatusExcludesOtherStatuses() {
        save(ExpenseType.REIMBURSEMENT, ExpenseStatus.REJECTED, "1.00");
        Long paid = save(ExpenseType.REIMBURSEMENT, ExpenseStatus.DISBURSED, "1.00").id;
        assertEquals(List.of(paid), expenses.findByStatusOrderByCreatedAtAsc(ExpenseStatus.DISBURSED)
                .stream().map(e -> e.id).toList());
    }

    @Test
    void findByStatusReturnsEmptyListWhenNothingMatches() {
        assertTrue(expenses.findByStatusOrderByCreatedAtAsc(ExpenseStatus.APPROVED).isEmpty());
    }
}
