package com.fintech.orgwise.expense.entity;

import jakarta.persistence.*;

/**
 * One row per event, locked with PESSIMISTIC_WRITE so that budget reservations for the same
 * event run one at a time. It replaces MCO1's lock on the event row.
 */
@Entity
@Table(name = "event_budget_locks")
public class EventBudgetLock {
    @Id
    public Long eventId;

    /** Required by JPA. */
    protected EventBudgetLock() {
    }

    /**
     * @param eventId event this row serializes
     */
    public EventBudgetLock(Long eventId) {
        this.eventId = eventId;
    }
}
