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
     *
     * <p><b>Precondition:</b> All arguments are non-null.</p>
     * <p><b>Postcondition:</b> The service is ready to run the approval workflow.</p>
     *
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
     * <p><b>Precondition:</b> caller is an active ASSOCIATE whose token carries an officer ID; dto
     * passed bean validation.</p>
     * <p><b>Postcondition:</b> A DRAFT owned by the caller is saved; an event expense fits its
     * event's remaining budget.</p>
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
     * Replaces the values of one of the caller's drafts.
     *
     * <p><b>Precondition:</b> caller owns the draft; dto passed bean validation.</p>
     * <p><b>Postcondition:</b> The draft holds the new values and its reservation still fits the
     * event budget.</p>
     *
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
     * <p><b>Precondition:</b> caller owns the expense.</p>
     * <p><b>Postcondition:</b> The draft is deleted; a non-draft is refused with 409 and kept.</p>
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
     * <p><b>Precondition:</b> caller owns the draft.</p>
     * <p><b>Postcondition:</b> The request is PENDING_FINANCE_APPROVAL with its stages and level
     * set.</p>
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
     * Returns one of the caller's own requests.
     *
     * <p><b>Precondition:</b> caller is authenticated.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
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
     * <p><b>Precondition:</b> caller is the active reviewer for the request's current stage and did
     * not request it.</p>
     * <p><b>Postcondition:</b> The stage is recorded; finance approval moves a reimbursement to
     * APPROVED and an event expense to operations; operations approval sends a MAJOR expense to the
     * president; any rejection is final.</p>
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

    /**
     * Checks that the request is waiting for this reviewer's stage.
     *
     * <p><b>Precondition:</b> All arguments are non-null.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @param e expense being decided
     * @param stage state of the reviewer's stage
     * @param expected status the request must have
     * @param reviewer reviewer name used in messages
     * @throws BusinessRuleException if the stage was already decided or is not current
     */
    private void checkStage(ExpenseRequest e, ApprovalStatus stage, ExpenseStatus expected, String reviewer) {
        require(stage != ApprovalStatus.APPROVED, "Request already approved by " + reviewer);
        require(stage != ApprovalStatus.DENIED, "Request already rejected");
        require(e.status == expected, "Decision is not allowed at the current approval stage");
    }

    /**
     * Loads an expense owned by the caller, hiding other officers' requests as not found.
     *
     * <p><b>Precondition:</b> caller is authenticated.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @param caller authenticated caller
     * @param id expense ID
     * @return the caller's expense
     * @throws ResourceNotFoundException if it does not exist or belongs to someone else
     */
    private ExpenseRequest owned(JwtPrincipal caller, Long id) {
        return expenses.findByIdAndRequesterUsername(id, caller.username()).orElseThrow(ExpenseService::notFound);
    }

    /**
     * Validates against event-service before changing the entity, then copies the values.
     *
     * <p><b>Precondition:</b> e is a draft or a new expense; dto passed bean validation.</p>
     * <p><b>Postcondition:</b> e holds the new values and stages; an event expense fits its budget,
     * and on any failure e is unchanged.</p>
     *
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
     *
     * <p><b>Precondition:</b> e has its type and amount set.</p>
     * <p><b>Postcondition:</b> e has its level and the finance, operations and president stages it
     * needs.</p>
     *
     * @param e expense
     */
    private void setStages(ExpenseRequest e) {
        boolean event = e.type == ExpenseType.EVENT_EXPENSE;
        e.level = event ? threshold.classify(e.amount) : null;
        e.financeStatus = ApprovalStatus.PENDING;
        e.operationsStatus = event ? ApprovalStatus.PENDING : ApprovalStatus.NOT_REQUIRED;
        e.presidentStatus = e.level == ExpenseLevel.MAJOR ? ApprovalStatus.PENDING : ApprovalStatus.NOT_REQUIRED;
    }

    /**
     * Checks that an amount fits in an event's remaining budget while holding the event's lock.
     *
     * <p><b>Precondition:</b> Called inside a READ_COMMITTED transaction.</p>
     * <p><b>Postcondition:</b> The event's lock is held until the transaction ends; the remote call
     * happened before the lock was taken.</p>
     *
     * @param eventId event to charge
     * @param amount amount to reserve
     * @param excludeId expense being edited, left out of the total; may be null
     * @throws BusinessRuleException if the amount exceeds the remaining budget
     * @throws ServiceUnavailableException if event-service is unavailable
     */
    private void reserve(Long eventId, BigDecimal amount, Long excludeId) {
        // Remote call first, so the lock is not held while waiting on the network.
        EventBudgetDTO event = events.getEvent(eventId);
        budgets.lock(eventId);
        BigDecimal remaining = event.plannedBudget().subtract(expenses.sumBudgetReservedByEvent(eventId, excludeId));
        require(amount.compareTo(remaining) <= 0,
                "Expense exceeds event remaining budget of PHP " + remaining.toPlainString());
    }

    /**
     * Creates the standard not-found error for expenses.
     *
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @return a new exception with a fixed message
     */
    private static ResourceNotFoundException notFound() {
        return new ResourceNotFoundException("Expense request not found");
    }

    /**
     * Fails with 409 when a business rule does not hold.
     *
     * <p><b>Precondition:</b> message is non-null.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @param condition rule that must hold
     * @param message explanation for the caller
     * @throws BusinessRuleException if the condition is false
     */
    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new BusinessRuleException(message);
        }
    }

    /**
     * Fails with 403 when the caller may not do this.
     *
     * <p><b>Precondition:</b> message is non-null.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @param condition permission that must hold
     * @param message explanation for the caller
     * @throws AccessDeniedException if the condition is false
     */
    private static void allow(boolean condition, String message) {
        if (!condition) {
            throw new AccessDeniedException(message);
        }
    }

    /**
     * Fails with 400 when the input is invalid.
     *
     * <p><b>Precondition:</b> message is non-null.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @param condition input rule that must hold
     * @param message explanation for the caller
     * @throws IllegalArgumentException if the condition is false
     */
    private static void valid(boolean condition, String message) {
        if (!condition) {
            throw new IllegalArgumentException(message);
        }
    }
}
