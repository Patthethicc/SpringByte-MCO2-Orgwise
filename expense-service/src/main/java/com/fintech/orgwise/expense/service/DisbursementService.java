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
     * @param id      expense ID
     * @param command treasury's command
     * @return the updated expense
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
     * @param id      expense ID
     * @param command treasury's command
     * @return the expense, unchanged unless this reference had disbursed it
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

    private ExpenseRequest locked(Long id) {
        return expenses.lockById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Expense request not found"));
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new BusinessRuleException(message);
        }
    }
}
