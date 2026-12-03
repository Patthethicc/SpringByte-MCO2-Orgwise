package com.fintech.orgwise.expense.repository;

import com.fintech.orgwise.expense.entity.EventBudgetLock;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

/** Storage for the per-event reservation locks. */
public interface EventBudgetLockRepository extends JpaRepository<EventBudgetLock, Long> {

    /**
     * Locks an event's row until the surrounding transaction ends.
     *
     * <p><b>Precondition:</b> Called inside a transaction.</p>
     * <p><b>Postcondition:</b> If the row exists, other transactions that lock it wait until this
     * transaction ends.</p>
     *
     * @param eventId event ID
     * @return the locked row, if it exists
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select l from EventBudgetLock l where l.eventId = :eventId")
    Optional<EventBudgetLock> lockByEventId(@Param("eventId") Long eventId);
}
