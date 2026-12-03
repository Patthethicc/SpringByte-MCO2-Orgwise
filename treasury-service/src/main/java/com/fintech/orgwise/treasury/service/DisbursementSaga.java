package com.fintech.orgwise.treasury.service;

import com.fintech.orgwise.treasury.client.ExpenseClient;
import com.fintech.orgwise.treasury.client.dto.DisbursementCommandDTO;
import com.fintech.orgwise.treasury.client.dto.ExpenseSnapshotDTO;
import com.fintech.orgwise.treasury.dto.TransferRecordDTO;
import com.fintech.orgwise.treasury.entity.TransferRecord;
import com.fintech.orgwise.treasury.exception.BusinessRuleException;
import com.fintech.orgwise.treasury.exception.DisbursementFailedException;
import com.fintech.orgwise.treasury.exception.ResourceNotFoundException;
import com.fintech.orgwise.treasury.security.JwtPrincipal;
import com.fintech.orgwise.treasury.security.Roles;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

/**
 * Orchestrates the disbursement saga that replaced MCO1's single-database
 * {@code TransferService.disburse} transaction (RFC-001 section 4).
 *
 * <pre>
 *  0. GET expense (Feign)            fail closed: 503/404/409, nothing changed
 *  1. reserveFunds (local tx)        lock balance, debit, transfer = PENDING
 *  2. POST expense/disburse (Feign)  idempotent on the transfer reference
 *  3a. success: completeTransfer     transfer = COMPLETED
 *  3b. failure: revert-disburse (best effort, Feign) then
 *      compensateTransfer (local tx) refund balance, transfer = FAILED
 * </pre>
 *
 * <p>This class is deliberately not {@code @Transactional}: each step commits on its own, so a
 * remote call never runs while the balance row is locked. A crash between steps leaves a PENDING
 * transfer that {@link PendingTransferReconciler} finishes later.</p>
 */
@Service
public class DisbursementSaga {

    private static final Logger log = LoggerFactory.getLogger(DisbursementSaga.class);

    private final TransferService transferService;
    private final ExpenseClient expenseClient;

    /**
     * <p><b>Precondition:</b> Both arguments are non-null.</p>
     * <p><b>Postcondition:</b> The saga is ready to run.</p>
     *
     * @param transferService local ledger operations
     * @param expenseClient   Feign client for expense-service
     */
    public DisbursementSaga(TransferService transferService, ExpenseClient expenseClient) {
        this.transferService = transferService;
        this.expenseClient = expenseClient;
    }

    /**
     * Pays out an approved expense.
     *
     * <p><b>Precondition:</b> actor is a FINANCE_HEAD; expenseId is positive. The method is not
     * transactional, so no lock is held during remote calls.</p>
     * <p><b>Postcondition:</b> Either the balance is lower by the expense amount, the transfer is
     * COMPLETED and the expense is DISBURSED; or the balance is back to its starting value and any
     * transfer created is FAILED.</p>
     *
     * @param expenseId expense to disburse
     * @param actor     the caller; must be a finance head
     * @return the COMPLETED transfer
     * @throws AccessDeniedException       if the caller is not a finance head
     * @throws ResourceNotFoundException   if the expense does not exist
     * @throws BusinessRuleException       if the expense is not approved or already disbursed
     * @throws com.fintech.orgwise.treasury.exception.InsufficientFundsException if the balance is too low
     * @throws com.fintech.orgwise.treasury.exception.ServiceUnavailableException if expense-service is down
     *                                     before any money moved
     * @throws DisbursementFailedException if step 2 failed and the saga was compensated
     */
    public TransferRecordDTO disburse(Long expenseId, JwtPrincipal actor) {
        if (actor == null || !actor.hasAnyRole(Roles.FINANCE_HEAD)) {
            throw new AccessDeniedException("Only the Finance Head can disburse funds");
        }
        if (expenseId == null || expenseId <= 0) {
            throw new IllegalArgumentException("expenseId must be a positive number");
        }

        ExpenseSnapshotDTO expense = expenseClient.getExpense(expenseId);
        if (expense == null) {
            throw new ResourceNotFoundException("Expense " + expenseId + " not found");
        }

        TransferRecord pending = transferService.reserveFunds(expense, actor);
        DisbursementCommandDTO command = new DisbursementCommandDTO(pending.getReference(), pending.getAmount(),
                actor.officerId(), actor.username());

        try {
            expenseClient.markDisbursed(expenseId, command);
        } catch (RuntimeException failure) {
            throw compensate(expenseId, pending, command, failure);
        }

        TransferRecord completed = transferService.completeTransfer(pending.getReference());
        log.info("Disbursed expense {} via transfer {}", expenseId, completed.getReference());
        return TransferRecordDTO.from(completed);
    }

    /**
     * Runs the compensating steps after saga step 2 failed: tries the remote revert, refunds the
     * balance and marks the transfer FAILED.
     *
     * <p><b>Precondition:</b> Step 1 committed and step 2 failed.</p>
     * <p><b>Postcondition:</b> The amount is refunded and the transfer is FAILED; revertPending is
     * set if the remote revert could not be confirmed.</p>
     *
     * @param expenseId expense being paid
     * @param pending the PENDING transfer from step 1
     * @param command the disbursement command sent in step 2
     * @param failure why step 2 failed
     * @return the exception to throw, carrying 409 for a rejection or 503 for an outage
     */
    private DisbursementFailedException compensate(Long expenseId, TransferRecord pending,
                                                   DisbursementCommandDTO command, RuntimeException failure) {
        log.warn("Step 2 failed for transfer {} (expense {}): {}. Compensating.", pending.getReference(), expenseId,
                failure.getMessage());
        boolean revertPending = !tryRevert(expenseId, command);
        TransferRecord failed = transferService.compensateTransfer(pending.getReference(),
                "Expense service did not confirm the disbursement: " + failure.getMessage(), revertPending);

        boolean rejected = failure instanceof BusinessRuleException || failure instanceof ResourceNotFoundException;
        HttpStatus status = rejected ? HttpStatus.CONFLICT : HttpStatus.SERVICE_UNAVAILABLE;
        String message = (rejected
                ? "Expense service rejected the disbursement: " + failure.getMessage() + ". "
                : "Expense service could not confirm the disbursement. ")
                + "The balance was restored and transfer " + failed.getReference() + " is FAILED.";
        return new DisbursementFailedException(message, failed.getReference(), status, failure);
    }

    /**
     * Asks expense-service to undo step 2 in case it applied it before failing (e.g. timeout).
     *
     * <p><b>Precondition:</b> Step 2 failed or its outcome is unknown.</p>
     * <p><b>Postcondition:</b> The expense is no longer DISBURSED by this reference if the call
     * succeeded; failures are logged, not thrown.</p>
     *
     * @return {@code true} if the revert was confirmed
     * @param expenseId expense to revert
     * @param command the original disbursement command
     */
    private boolean tryRevert(Long expenseId, DisbursementCommandDTO command) {
        try {
            expenseClient.revertDisbursement(expenseId, command);
            return true;
        } catch (RuntimeException e) {
            log.warn("Could not confirm revert of expense {} for transfer {}: {}. The reconciler will retry.",
                    expenseId, command.transferReference(), e.getMessage());
            return false;
        }
    }
}
