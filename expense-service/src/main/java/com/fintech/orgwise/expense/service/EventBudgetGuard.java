package com.fintech.orgwise.expense.service;

import com.fintech.orgwise.expense.entity.EventBudgetLock;
import com.fintech.orgwise.expense.repository.EventBudgetLockRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

/** Serializes budget checks for one event. */
@Component
public class EventBudgetGuard {

    private final EventBudgetLockRepository locks;
    private final TransactionTemplate newTransaction;

    /**
     * @param locks        lock rows
     * @param transactions transaction manager
     */
    public EventBudgetGuard(EventBudgetLockRepository locks, PlatformTransactionManager transactions) {
        this.locks = locks;
        this.newTransaction = new TransactionTemplate(transactions);
        this.newTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    /**
     * Locks the event until the current transaction ends. A missing row is first created in its
     * own transaction, so two first-time callers cannot abort each other's work.
     *
     * @param eventId event ID
     */
    public void lock(Long eventId) {
        if (!locks.existsById(eventId)) {
            try {
                newTransaction.executeWithoutResult(s -> locks.saveAndFlush(new EventBudgetLock(eventId)));
            } catch (DataIntegrityViolationException alreadyCreated) {
                // Another request created the row first; lock that one.
            }
        }
        locks.lockByEventId(eventId).orElseThrow(() -> new IllegalStateException("Missing budget lock row"));
    }
}
