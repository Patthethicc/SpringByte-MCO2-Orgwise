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

    /**
     * Required by JPA.
     *
     * <p><b>Precondition:</b> Called only by JPA when loading a row.</p>
     * <p><b>Postcondition:</b> An empty instance exists for JPA to populate.</p>
     */
    protected EventBudgetLock() {
    }

    /**
     * Creates the lock row for one event.
     *
     * <p><b>Precondition:</b> eventId is non-null.</p>
     * <p><b>Postcondition:</b> An unsaved lock row for the event exists.</p>
     *
     * @param eventId event this row serializes
     */
    public EventBudgetLock(Long eventId) {
        this.eventId = eventId;
    }
}
