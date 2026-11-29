package com.fintech.orgwise.expense.service;

import com.fintech.orgwise.common.exception.BusinessRuleException;
import com.fintech.orgwise.common.exception.ResourceNotFoundException;
import com.fintech.orgwise.common.security.JwtPrincipal;
import com.fintech.orgwise.expense.client.EventClient;
import com.fintech.orgwise.expense.client.dto.EventBudgetDTO;
import com.fintech.orgwise.expense.dto.*;
import com.fintech.orgwise.expense.entity.*;
import com.fintech.orgwise.expense.repository.ExpenseRepository;
import com.fintech.orgwise.expense.security.AccountSecurity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Draft lifecycle, submission and staged approval, with MCO1's rules.
 * Writes use READ_COMMITTED so the reservation total read after taking the event lock includes
 * rows committed by whoever held the lock before (MySQL's default isolation could miss them).
 */
@Service
public class ExpenseService {

    private final ExpenseRepository expenses;
    private final EventClient events;
    private final EventBudgetGuard budgets;
    private final OfficerDirectory officers;
    private final ExpenseThreshold threshold;
    private final AccountSecurity ownership;

    /**
     * Creates the service from its collaborators.
     * @param expenses expense service or storage
     * @param events event-service client
     * @param budgets event budget lock
     * @param officers officer checks
     * @param threshold level classifier
     * @param ownership ownership checks
     */
    public ExpenseService(ExpenseRepository expenses, EventClient events, EventBudgetGuard budgets,
                          OfficerDirectory officers, ExpenseThreshold threshold, AccountSecurity ownership) {
        this.expenses = expenses;
        this.events = events;
        this.budgets = budgets;
        this.officers = officers;
        this.threshold = threshold;
        this.ownership = ownership;
    }

    /**
     * Creates a draft. An event expense reserves budget immediately.
     *
     * @param caller associate creating the draft
     * @param dto    draft values
     * @return the saved draft
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ExpenseResponseDTO createDraft(JwtPrincipal caller, ExpenseRequestDTO dto) {
        String name = officers.requireActive(caller, "ASSOCIATE", "Only associates may request expenses");
        allow(caller.officerId() != null, "Token has no officer ID");
        ExpenseRequest e = new ExpenseRequest();
        e.requesterId = caller.officerId();
        e.requesterUsername = caller.username();
        e.requesterName = name;
        apply(e, dto);
        return ExpenseResponseDTO.from(expenses.save(e));
    }

    /**
     * @param caller owner
     * @param id     draft ID
     * @param dto    new values
     * @return the updated draft
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ExpenseResponseDTO updateDraft(JwtPrincipal caller, Long id, ExpenseRequestDTO dto) {
        ExpenseRequest e = owned(caller, id);
        require(e.status == ExpenseStatus.DRAFT, "Only drafts may be edited");
        apply(e, dto);
        return ExpenseResponseDTO.from(e);
    }

    /**
     * Deletes a draft, which releases its reservation.
     *
     * @param caller owner
     * @param id     draft ID
     */
    @Transactional
    public void deleteDraft(JwtPrincipal caller, Long id) {
        ExpenseRequest e = owned(caller, id);
        require(e.status == ExpenseStatus.DRAFT, "Only drafts may be deleted");
        expenses.delete(e);
    }

    /**
     * Sends a draft to finance. Event expenses are re-checked against the current budget.
     *
     * @param caller owner
     * @param id     draft ID
     * @return the submitted request
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ExpenseResponseDTO submit(JwtPrincipal caller, Long id) {
        ExpenseRequest e = owned(caller, id);
        require(e.status == ExpenseStatus.DRAFT, "Only drafts may be submitted");
        if (e.type == ExpenseType.EVENT_EXPENSE) {
            valid(e.eventId != null, "Event is required for event expenses");
            reserve(e.eventId, e.amount, e.id);
        }
        setStages(e);
        e.status = ExpenseStatus.PENDING_FINANCE_APPROVAL;
        return ExpenseResponseDTO.from(e);
    }

    /**
     * @param caller owner
     * @param id     expense ID
     * @return the caller's own request; others are hidden as not found
     */
    @Transactional(readOnly = true)
    public ExpenseResponseDTO getOwned(JwtPrincipal caller, Long id) {
        return ExpenseResponseDTO.from(owned(caller, id));
    }

    /**
     * Approves or rejects the current stage. Rejection is final and releases the reservation.
     *
     * @param caller   reviewer
     * @param id       expense ID
     * @param decision the decision
     * @return the updated request
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ExpenseResponseDTO decide(JwtPrincipal caller, Long id, DecisionDTO decision) {
        ExpenseRequest e = expenses.lockById(id).orElseThrow(ExpenseService::notFound);
        allow(!ownership.isOwnRequest(id, caller.username()), "Self-approval is not allowed");
        officers.requireActive(caller, caller.role(), "Officer role does not match approval stage");
        require(e.status != ExpenseStatus.REJECTED, "Request already rejected");
        require(e.status != ExpenseStatus.DISBURSED, "Request already disbursed");

        boolean approve = decision.approve();
        ApprovalStatus outcome = approve ? ApprovalStatus.APPROVED : ApprovalStatus.DENIED;
        LocalDateTime now = LocalDateTime.now();

        switch (caller.role()) {
            case "FINANCE_HEAD" -> {
                checkStage(e, e.financeStatus, ExpenseStatus.PENDING_FINANCE_APPROVAL, "finance head");
                e.financeApprover = caller.username();
                e.financeDecidedAt = now;
                e.financeComment = decision.comment();
                e.financeStatus = outcome;
                e.status = !approve ? ExpenseStatus.REJECTED : e.type == ExpenseType.REIMBURSEMENT
                        ? ExpenseStatus.APPROVED : ExpenseStatus.PENDING_OPERATIONS_APPROVAL;
            }
            case "OPERATIONS_HEAD" -> {
                checkStage(e, e.operationsStatus, ExpenseStatus.PENDING_OPERATIONS_APPROVAL, "operations head");
                e.operationsApprover = caller.username();
                e.operationsDecidedAt = now;
                e.operationsComment = decision.comment();
                e.operationsStatus = outcome;
                e.status = !approve ? ExpenseStatus.REJECTED : e.level == ExpenseLevel.MAJOR
                        ? ExpenseStatus.PENDING_PRESIDENT_APPROVAL : ExpenseStatus.APPROVED;
            }
            case "PRESIDENT" -> {
                checkStage(e, e.presidentStatus, ExpenseStatus.PENDING_PRESIDENT_APPROVAL, "president");
                e.presidentApprover = caller.username();
                e.presidentDecidedAt = now;
                e.presidentComment = decision.comment();
                e.presidentStatus = outcome;
                e.status = approve ? ExpenseStatus.APPROVED : ExpenseStatus.REJECTED;
            }
            default -> throw new BusinessRuleException(
                    "Decision is not allowed at the current approval stage");
        }
        return ExpenseResponseDTO.from(e);
    }

    private void checkStage(ExpenseRequest e, ApprovalStatus stage, ExpenseStatus expected, String reviewer) {
        require(stage != ApprovalStatus.APPROVED, "Request already approved by " + reviewer);
        require(stage != ApprovalStatus.DENIED, "Request already rejected");
        require(e.status == expected, "Decision is not allowed at the current approval stage");
    }

    private ExpenseRequest owned(JwtPrincipal caller, Long id) {
        return expenses.findByIdAndRequesterUsername(id, caller.username()).orElseThrow(ExpenseService::notFound);
    }

    /**
     * Validates against event-service before changing the entity, then copies the values.
     * @param e expense
     * @param dto request body
     */
    private void apply(ExpenseRequest e, ExpenseRequestDTO dto) {
        if (dto.type() == ExpenseType.EVENT_EXPENSE) {
            valid(dto.eventId() != null, "Event is required for event expenses");
            reserve(dto.eventId(), dto.amount(), e.id);
        } else if (dto.eventId() != null) {
            events.getEvent(dto.eventId()); // a linked event must exist
        }
        e.type = dto.type();
        e.description = dto.description();
        e.amount = dto.amount();
        e.eventId = dto.eventId();
        setStages(e);
    }

    /**
     * Sets the level and which stages the request needs.
     * @param e expense
     */
    private void setStages(ExpenseRequest e) {
        boolean event = e.type == ExpenseType.EVENT_EXPENSE;
        e.level = event ? threshold.classify(e.amount) : null;
        e.financeStatus = ApprovalStatus.PENDING;
        e.operationsStatus = event ? ApprovalStatus.PENDING : ApprovalStatus.NOT_REQUIRED;
        e.presidentStatus = e.level == ExpenseLevel.MAJOR ? ApprovalStatus.PENDING : ApprovalStatus.NOT_REQUIRED;
    }

    private void reserve(Long eventId, BigDecimal amount, Long excludeId) {
        // Remote call first, so the lock is not held while waiting on the network.
        EventBudgetDTO event = events.getEvent(eventId);
        budgets.lock(eventId);
        BigDecimal remaining = event.plannedBudget().subtract(expenses.sumBudgetReservedByEvent(eventId, excludeId));
        require(amount.compareTo(remaining) <= 0,
                "Expense exceeds event remaining budget of PHP " + remaining.toPlainString());
    }

    private static ResourceNotFoundException notFound() {
        return new ResourceNotFoundException("Expense request not found");
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new BusinessRuleException(message);
        }
    }

    private static void allow(boolean condition, String message) {
        if (!condition) {
            throw new AccessDeniedException(message);
        }
    }

    private static void valid(boolean condition, String message) {
        if (!condition) {
            throw new IllegalArgumentException(message);
        }
    }
}
