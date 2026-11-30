package com.fintech.orgwise.expense.service;

import com.fintech.orgwise.common.exception.ServiceUnavailableException;
import com.fintech.orgwise.common.exception.ResourceNotFoundException;
import com.fintech.orgwise.common.exception.BusinessRuleException;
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
class ExpenseServiceTest {
    @Mock ExpenseRepository expenses;
    @Mock EventClient events;
    @Mock EventBudgetGuard budgets;
    @Mock OfficerDirectory officers;
    ExpenseService service;

    @BeforeEach
    void setUp() {
        service = new ExpenseService(expenses, events, budgets, officers,
                new ExpenseThreshold(money("5000.00")), new AccountSecurity(expenses));
        lenient().when(officers.requireActive(any(), anyString(), anyString())).thenReturn("Ana Reyes");
        lenient().when(expenses.save(any())).thenAnswer(i -> i.getArgument(0));
    }

    void budget(String planned, String reserved) {
        when(events.getEvent(3L)).thenReturn(new EventBudgetDTO(3L, "Forum", money(planned)));
        when(expenses.sumBudgetReservedByEvent(eq(3L), any())).thenReturn(money(reserved));
    }

    ExpenseRequest owned(ExpenseType type, ExpenseStatus status, String amount) {
        ExpenseRequest e = expense(type, status, amount);
        e.id = 8L;
        when(expenses.findByIdAndRequesterUsername(8L, "ana")).thenReturn(Optional.of(e));
        return e;
    }

    ExpenseRequest queued(ExpenseType type, ExpenseStatus status, String amount) {
        ExpenseRequest e = expense(type, status, amount);
        when(expenses.lockById(8L)).thenReturn(Optional.of(e));
        return e;
    }

    static HttpStatus statusOf(Runnable action) {
        RuntimeException ex = assertThrows(RuntimeException.class, action::run);
        if (ex instanceof ResourceNotFoundException) return HttpStatus.NOT_FOUND;
        if (ex instanceof BusinessRuleException) return HttpStatus.CONFLICT;
        if (ex instanceof AccessDeniedException) return HttpStatus.FORBIDDEN;
        if (ex instanceof IllegalArgumentException) return HttpStatus.BAD_REQUEST;
        if (ex instanceof ServiceUnavailableException) return HttpStatus.SERVICE_UNAVAILABLE;
        throw ex;
    }

    static ExpenseRequestDTO eventDto(String amount) {
        return new ExpenseRequestDTO(ExpenseType.EVENT_EXPENSE, "Venue", money(amount), 3L);
    }

    static ExpenseRequestDTO reimbursement(Long eventId) {
        return new ExpenseRequestDTO(ExpenseType.REIMBURSEMENT, "Taxi", money("100.00"), eventId);
    }

    @ParameterizedTest(name = "createDraft {0} -> level {1}, president {2}")
    @CsvSource({"4999.99,MINOR,NOT_REQUIRED", "5000.00,MAJOR,PENDING", "5000.01,MAJOR,PENDING"})
    void createDraftClassifiesEventExpense(String amount, ExpenseLevel level, ApprovalStatus president) {
        budget("10000", "0");
        var view = service.createDraft(ANA, eventDto(amount));
        assertEquals(ExpenseStatus.DRAFT, view.status());
        assertEquals(level, view.level());
        assertEquals(president, view.presidentStatus());
        assertEquals("Ana Reyes", view.requesterName());
        verify(budgets).lock(3L);
    }

    @Test
    void createDraftAllowsExactlyTheRemainingBudgetAndRejectsOneCentMore() {
        budget("10000", "6000");
        assertDoesNotThrow(() -> service.createDraft(ANA, eventDto("4000.00")));
        var ex = assertThrows(BusinessRuleException.class, () -> service.createDraft(ANA, eventDto("4000.01")));
        assertEquals("Expense exceeds event remaining budget of PHP 4000", ex.getMessage());
    }

    @Test
    void createDraftReimbursementNeedsOnlyFinanceAndNoEventCall() {
        var view = service.createDraft(ANA, reimbursement(null));
        assertNull(view.level());
        assertEquals(ApprovalStatus.NOT_REQUIRED, view.operationsStatus());
        verifyNoInteractions(events, budgets);
    }

    @Test
    void createDraftRejectsEventExpenseWithoutEventAndTokenWithoutOfficerId() {
        assertEquals(HttpStatus.BAD_REQUEST, statusOf(() -> service.createDraft(ANA,
                new ExpenseRequestDTO(ExpenseType.EVENT_EXPENSE, "x", money("1"), null))));
        assertEquals(HttpStatus.FORBIDDEN, statusOf(() -> service.createDraft(
                new JwtPrincipal(null, "ana", "ASSOCIATE"), reimbursement(null))));
        verify(expenses, never()).save(any());
    }

    @Test
    void createDraftSavesNothingWhenEventServiceIsDown() {
        when(events.getEvent(3L)).thenThrow(new ServiceUnavailableException("down"));
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, statusOf(() -> service.createDraft(ANA, eventDto("1"))));
        verify(expenses, never()).save(any());
    }

    @Test
    void createDraftChecksThatAnOptionalLinkedEventExists() {
        service.createDraft(ANA, reimbursement(3L));
        verify(events).getEvent(3L);
    }

    @Test
    void updateDraftEditsAndExcludesItselfFromReservation() {
        owned(ExpenseType.EVENT_EXPENSE, ExpenseStatus.DRAFT, "100");
        budget("10000", "0");
        assertEquals(money("200"), service.updateDraft(ANA, 8L, eventDto("200")).amount());
        verify(expenses).sumBudgetReservedByEvent(3L, 8L);
    }

    @ParameterizedTest(name = "updateDraft rejects {0}")
    @EnumSource(value = ExpenseStatus.class, names = {"PENDING_FINANCE_APPROVAL", "APPROVED", "REJECTED"})
    void updateDraftRejectsNonDraft(ExpenseStatus status) {
        owned(ExpenseType.REIMBURSEMENT, status, "10");
        assertEquals(HttpStatus.CONFLICT, statusOf(() -> service.updateDraft(ANA, 8L, reimbursement(null))));
    }

    @Test
    void updateDraftLeavesEntityUnchangedWhenOverBudget() {
        ExpenseRequest e = owned(ExpenseType.EVENT_EXPENSE, ExpenseStatus.DRAFT, "100");
        budget("150", "0");
        assertEquals(HttpStatus.CONFLICT, statusOf(() -> service.updateDraft(ANA, 8L, eventDto("151"))));
        assertEquals(money("100"), e.amount);
    }

    @Test
    void updateDraftToReimbursementClearsLevel() {
        owned(ExpenseType.EVENT_EXPENSE, ExpenseStatus.DRAFT, "9000");
        var view = service.updateDraft(ANA, 8L, reimbursement(null));
        assertNull(view.level());
        assertNull(view.eventId());
    }

    @Test
    void deleteDraftRemovesOwnedDraft() {
        ExpenseRequest e = owned(ExpenseType.REIMBURSEMENT, ExpenseStatus.DRAFT, "20");
        service.deleteDraft(ANA, 8L);
        verify(expenses).delete(e);
    }

    @Test
    void deleteDraftRejectsSubmitted() {
        owned(ExpenseType.REIMBURSEMENT, ExpenseStatus.APPROVED, "20");
        assertEquals(HttpStatus.CONFLICT, statusOf(() -> service.deleteDraft(ANA, 8L)));
        verify(expenses, never()).delete(any());
    }

    @Test
    void deleteDraftHidesOtherPeoplesRequests() {
        assertEquals(HttpStatus.NOT_FOUND, statusOf(() -> service.deleteDraft(ANA, 8L)));
    }

    @Test
    void submitReimbursementRequiresOnlyFinance() {
        owned(ExpenseType.REIMBURSEMENT, ExpenseStatus.DRAFT, "9000");
        var view = service.submit(ANA, 8L);
        assertEquals(ExpenseStatus.PENDING_FINANCE_APPROVAL, view.status());
        assertEquals(ApprovalStatus.NOT_REQUIRED, view.presidentStatus());
    }

    @Test
    void submitEventExpenseRechecksTheBudget() {
        owned(ExpenseType.EVENT_EXPENSE, ExpenseStatus.DRAFT, "6000");
        budget("5000", "0");
        assertEquals(HttpStatus.CONFLICT, statusOf(() -> service.submit(ANA, 8L)));
    }

    @Test
    void submitRejectsRepeatAndMissingEvent() {
        ExpenseRequest e = owned(ExpenseType.EVENT_EXPENSE, ExpenseStatus.PENDING_FINANCE_APPROVAL, "1");
        assertEquals(HttpStatus.CONFLICT, statusOf(() -> service.submit(ANA, 8L)));
        e.status = ExpenseStatus.DRAFT;
        e.eventId = null;
        assertEquals(HttpStatus.BAD_REQUEST, statusOf(() -> service.submit(ANA, 8L)));
    }

    @ParameterizedTest(name = "getOwned returns own {0}")
    @EnumSource(value = ExpenseStatus.class, names = {"DRAFT", "APPROVED", "DISBURSED"})
    void getOwnedReturnsOwnRequest(ExpenseStatus status) {
        owned(ExpenseType.REIMBURSEMENT, status, "5");
        assertEquals(status, service.getOwned(ANA, 8L).status());
    }

    @Test
    void getOwnedHidesForeignRequest() {
        assertEquals(HttpStatus.NOT_FOUND, statusOf(() -> service.getOwned(ANA, 8L)));
    }

    @ParameterizedTest(name = "decide {0} on {1} PHP {2} approve={3} -> {4}")
    @CsvSource({
            "FINANCE_HEAD,REIMBURSEMENT,100,true,APPROVED",
            "FINANCE_HEAD,EVENT_EXPENSE,100,true,PENDING_OPERATIONS_APPROVAL",
            "FINANCE_HEAD,EVENT_EXPENSE,100,false,REJECTED",
            "OPERATIONS_HEAD,EVENT_EXPENSE,100,true,APPROVED",
            "OPERATIONS_HEAD,EVENT_EXPENSE,5000,true,PENDING_PRESIDENT_APPROVAL",
            "OPERATIONS_HEAD,EVENT_EXPENSE,5000,false,REJECTED",
            "PRESIDENT,EVENT_EXPENSE,5000,true,APPROVED",
            "PRESIDENT,EVENT_EXPENSE,5000,false,REJECTED"})
    void decideMovesThroughStages(String role, ExpenseType type, String amount, boolean approve, ExpenseStatus next) {
        ExpenseStatus current = switch (role) {
            case "FINANCE_HEAD" -> ExpenseStatus.PENDING_FINANCE_APPROVAL;
            case "OPERATIONS_HEAD" -> ExpenseStatus.PENDING_OPERATIONS_APPROVAL;
            default -> ExpenseStatus.PENDING_PRESIDENT_APPROVAL;
        };
        queued(type, current, amount);
        var view = service.decide(new JwtPrincipal(9L, "reviewer", role), 8L, new DecisionDTO(approve, "ok"));
        assertEquals(next, view.status());
        assertTrue(List.of(view.financeComment() + "", view.operationsComment() + "", view.presidentComment() + "")
                .contains("ok"));
    }

    @Test
    void decideForbidsSelfApproval() {
        queued(ExpenseType.REIMBURSEMENT, ExpenseStatus.PENDING_FINANCE_APPROVAL, "1");
        when(expenses.existsByIdAndRequesterUsername(8L, "finance")).thenReturn(true);
        assertEquals(HttpStatus.FORBIDDEN, statusOf(() -> service.decide(FINANCE, 8L, new DecisionDTO(true, null))));
    }

    @ParameterizedTest(name = "decide on {0} is a conflict")
    @CsvSource({"REJECTED,Request already rejected", "DISBURSED,Request already disbursed",
            "DRAFT,Decision is not allowed at the current approval stage"})
    void decideRejectsWrongState(ExpenseStatus status, String message) {
        queued(ExpenseType.REIMBURSEMENT, status, "1");
        var ex = assertThrows(BusinessRuleException.class, () -> service.decide(FINANCE, 8L, new DecisionDTO(true, null)));
        assertEquals(message, ex.getMessage());
    }

    @ParameterizedTest(name = "decide again after {0}")
    @CsvSource({"APPROVED,Request already approved by finance head", "DENIED,Request already rejected"})
    void decideRejectsRepeatDecision(ApprovalStatus earlier, String message) {
        queued(ExpenseType.EVENT_EXPENSE, ExpenseStatus.PENDING_OPERATIONS_APPROVAL, "1").financeStatus = earlier;
        var ex = assertThrows(BusinessRuleException.class, () -> service.decide(FINANCE, 8L, new DecisionDTO(true, null)));
        assertEquals(message, ex.getMessage());
    }

    @Test
    void decideRejectsFutureStageUnknownIdAndNonReviewerRole() {
        queued(ExpenseType.EVENT_EXPENSE, ExpenseStatus.PENDING_FINANCE_APPROVAL, "5000");
        assertEquals(HttpStatus.CONFLICT, statusOf(() -> service.decide(PRES, 8L, new DecisionDTO(true, null))));
        assertEquals(HttpStatus.CONFLICT, statusOf(() -> service.decide(ANA, 8L, new DecisionDTO(true, null))));
        assertEquals(HttpStatus.NOT_FOUND, statusOf(() -> service.decide(PRES, 99L, new DecisionDTO(true, null))));
    }
}
