package com.fintech.orgwise.expense.entity;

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

class ExpenseRequestTest {
    @ParameterizedTest(name = "defaults and timestamps, run {0}")
    @ValueSource(ints = {1, 2, 3})
    void lifecycle(int run) throws InterruptedException {
        ExpenseRequest e = new ExpenseRequest();
        assertEquals(ExpenseStatus.DRAFT, e.status);
        e.onCreate();
        assertEquals(e.createdAt, e.updatedAt);
        Thread.sleep(run);
        e.onUpdate();
        assertTrue(e.updatedAt.isAfter(e.createdAt));
    }

    @ParameterizedTest(name = "keys for {0}")
    @ValueSource(longs = {1, 2, 3})
    void keyConstructors(long id) {
        assertEquals(id, new EventBudgetLock(id).eventId);
        assertEquals("r" + id, new RetiredTransfer("r" + id).reference);
    }

    @ParameterizedTest(name = "DTO factories for {0}")
    @EnumSource(value = ExpenseStatus.class, names = {"DRAFT", "APPROVED", "REJECTED"})
    void dtoFactories(ExpenseStatus status) {
        ExpenseRequest e = expense(ExpenseType.EVENT_EXPENSE, status, "10");
        assertEquals("ana", ExpenseResponseDTO.from(e).requester());
        assertEquals(status, ExpenseSnapshotDTO.from(e).status());
    }

    @ParameterizedTest(name = "snapshot fits treasury columns for a {0}-character description")
    @ValueSource(ints = {1, 200, 201, 500})
    void snapshotFitsTreasuryColumns(int length) {
        ExpenseRequest e = expense(ExpenseType.REIMBURSEMENT, ExpenseStatus.APPROVED, "10");
        e.description = "x".repeat(length);
        e.requesterName = "n".repeat(Math.min(length, 120));
        var snapshot = ExpenseSnapshotDTO.from(e);
        assertEquals(Math.min(length, 200), snapshot.title().length());
        assertTrue(snapshot.requesterName().length() <= 100);
        assertEquals(length, snapshot.description().length());
    }

    @Test
    void snapshotDoesNotSplitAnEmoji() {
        ExpenseRequest e = expense(ExpenseType.REIMBURSEMENT, ExpenseStatus.APPROVED, "10");
        e.description = "x".repeat(198) + "\uD83D\uDE00" + "tail";
        String title = ExpenseSnapshotDTO.from(e).title();
        assertTrue(title.length() <= 200);
        assertFalse(Character.isHighSurrogate(title.charAt(title.length() - 2)));
    }

    @Test
    void onCreateReplacesAnyPresetTimestamps() {
        ExpenseRequest e = new ExpenseRequest();
        var old = java.time.LocalDateTime.of(2000, 1, 1, 0, 0);
        e.createdAt = e.updatedAt = old;
        e.onCreate();
        assertTrue(e.createdAt.isAfter(old));
        assertEquals(e.createdAt, e.updatedAt);
    }

    @Test
    void onCreateLeavesStatusAndStagesAlone() {
        ExpenseRequest e = expense(ExpenseType.EVENT_EXPENSE, ExpenseStatus.APPROVED, "6000");
        e.onCreate();
        assertEquals(ExpenseStatus.APPROVED, e.status);
        assertEquals(ApprovalStatus.PENDING, e.presidentStatus);
    }

    @Test
    void onUpdateKeepsCreationTime() {
        ExpenseRequest e = new ExpenseRequest();
        var created = java.time.LocalDateTime.of(2000, 1, 1, 0, 0);
        e.createdAt = e.updatedAt = created;
        e.onUpdate();
        assertEquals(created, e.createdAt);
        assertTrue(e.updatedAt.isAfter(created));
    }

    @Test
    void onUpdateReplacesAnOlderUpdateTime() {
        ExpenseRequest e = new ExpenseRequest();
        var old = java.time.LocalDateTime.of(2001, 1, 1, 0, 0);
        e.updatedAt = old;
        e.onUpdate();
        assertTrue(e.updatedAt.isAfter(old));
        assertNull(e.createdAt);
    }
}
