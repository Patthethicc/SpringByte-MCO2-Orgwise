package com.fintech.orgwise.expense.service;

import com.fintech.orgwise.common.exception.BusinessRuleException;
import com.fintech.orgwise.common.exception.ResourceNotFoundException;
import com.fintech.orgwise.expense.client.EventClient;
import com.fintech.orgwise.expense.dto.*;
import com.fintech.orgwise.expense.entity.*;
import com.fintech.orgwise.expense.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

/** Expense-side steps of the disbursement saga. Both are idempotent by transfer reference. */
@Service
public class DisbursementService {

    private final ExpenseRepository expenses;
    private final RetiredTransferRepository retired;
    private final EventClient events;
    private final EventBudgetGuard budgets;

    /**
     * Creates the service from its collaborators.
     *
     * <p><b>Precondition:</b> All arguments are non-null.</p>
     * <p><b>Postcondition:</b> The service is ready to run the expense-side saga steps.</p>
     *
     * @param expenses expense service or storage
     * @param retired reverted references
     * @param events event-service client
     * @param budgets event budget lock
     */
    public DisbursementService(ExpenseRepository expenses, RetiredTransferRepository retired, EventClient events,
                               EventBudgetGuard budgets) {
        this.expenses = expenses;
        this.retired = retired;
        this.events = events;
        this.budgets = budgets;
    }

    /**
     * Marks an approved expense as paid, keeping MCO1's last event-budget check.
     *
     * <p><b>Precondition:</b> The expense is APPROVED and command.amount equals its amount;
     * treasury has already debited the balance.</p>
     * <p><b>Postcondition:</b> The expense is DISBURSED with this reference; a repeat with the same
     * reference returns it unchanged.</p>
     *
     * @param id      expense ID
     * @param command treasury's command
     * @return the updated expense
     * @throws ResourceNotFoundException if the expense does not exist
     * @throws BusinessRuleException if it is not approved, the amount differs, the reference was
     *     reverted, it was paid by another reference, or its event is over budget
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ExpenseSnapshotDTO disburse(Long id, DisbursementCommandDTO command) {
        ExpenseRequest e = locked(id);
        String reference = command.transferReference();
        if (e.status == ExpenseStatus.DISBURSED) {
            require(reference.equals(e.transferReference), "Expense already disbursed");
            return ExpenseSnapshotDTO.from(e);
        }
        require(!retired.existsById(reference), "Transfer reference was already reverted");
        require(e.status == ExpenseStatus.APPROVED, "Only fully approved requests may be disbursed");
        require(command.amount().compareTo(e.amount) == 0, "Transfer amount does not match the expense amount");
        if (e.eventId != null) {
            BigDecimal planned = events.getEvent(e.eventId).plannedBudget();
            budgets.lock(e.eventId);
            require(expenses.sumBudgetReservedByEvent(e.eventId, null).compareTo(planned) <= 0,
                    "Event budget exceeded; disbursement blocked");
        }
        e.status = ExpenseStatus.DISBURSED;
        e.transferReference = reference;
        return ExpenseSnapshotDTO.from(e);
    }

    /**
     * Compensates a disbursement. Retires the reference so a delayed disburse cannot apply later.
     *
     * <p><b>Precondition:</b> command carries the reference of the failed transfer.</p>
     * <p><b>Postcondition:</b> If this reference paid the expense it is APPROVED again with no
     * reference; in every case the reference is retired.</p>
     *
     * @param id      expense ID
     * @param command treasury's command
     * @return the expense, unchanged unless this reference had disbursed it
     * @throws ResourceNotFoundException if the expense does not exist
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ExpenseSnapshotDTO revert(Long id, DisbursementCommandDTO command) {
        ExpenseRequest e = locked(id);
        String reference = command.transferReference();
        if (e.status == ExpenseStatus.DISBURSED && reference.equals(e.transferReference)) {
            e.status = ExpenseStatus.APPROVED;
            e.transferReference = null;
        }
        if (!retired.existsById(reference)) {
            retired.save(new RetiredTransfer(reference));
        }
        return ExpenseSnapshotDTO.from(e);
    }

    /**
     * Loads an expense with a row lock, or fails with 404.
     *
     * <p><b>Precondition:</b> Called inside a transaction.</p>
     * <p><b>Postcondition:</b> The expense row stays locked until the transaction ends.</p>
     *
     * @param id expense ID
     * @return the locked expense
     * @throws ResourceNotFoundException if no expense has that ID
     */
    private ExpenseRequest locked(Long id) {
        return expenses.lockById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Expense request not found"));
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
}
