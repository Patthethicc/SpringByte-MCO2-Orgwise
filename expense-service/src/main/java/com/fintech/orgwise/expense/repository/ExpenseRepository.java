package com.fintech.orgwise.expense.repository;

import com.fintech.orgwise.expense.entity.*;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

/** Expense queries, ported from MCO1 with officer and event relations replaced by ID columns. */
public interface ExpenseRepository extends JpaRepository<ExpenseRequest, Long> {

    /**
     * Finds an expense only if the given user requested it.
     *
     * <p><b>Precondition:</b> Both arguments are non-null.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @param id expense ID
     * @param username owner
     * @return the expense only if that user owns it
     */
    Optional<ExpenseRequest> findByIdAndRequesterUsername(Long id, String username);

    /**
     * Checks whether the given user requested an expense.
     *
     * <p><b>Precondition:</b> Both arguments are non-null.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @param id expense ID
     * @param username owner
     * @return whether that user owns the expense
     */
    boolean existsByIdAndRequesterUsername(Long id, String username);

    /**
     * Checks whether any expense references an event.
     *
     * <p><b>Precondition:</b> eventId is non-null.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @param eventId event ID
     * @return whether any expense references the event
     */
    boolean existsByEventId(Long eventId);

    /**
     * Lists expenses with one status, oldest first.
     *
     * <p><b>Precondition:</b> status is non-null.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @param status status to match
     * @return matching expenses, oldest first
     */
    List<ExpenseRequest> findByStatusOrderByCreatedAtAsc(ExpenseStatus status);

    /**
     * Filtered search; a null argument disables that filter. {@code toDate} is exclusive.
     *
     * <p><b>Precondition:</b> pageable is non-null.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @param owner owner
     * @param type type filter
     * @param eventId event ID
     * @param status status to match
     * @param level level filter
     * @param fromDate first creation date
     * @param toDate last creation date
     * @param pageable pageable
     * @return one page of matching expenses
     */
    @Query("select e from ExpenseRequest e where (:owner is null or e.requesterUsername=:owner) and (:type is null or e.type=:type) and (:eventId is null or e.eventId=:eventId) and (:status is null or e.status=:status) and (:level is null or e.level=:level) and (:fromDate is null or e.createdAt>=:fromDate) and (:toDate is null or e.createdAt<:toDate)")
    Page<ExpenseRequest> search(@Param("owner") String owner, @Param("type") ExpenseType type, @Param("eventId") Long eventId, @Param("status") ExpenseStatus status, @Param("level") ExpenseLevel level, @Param("fromDate") LocalDateTime fromDate, @Param("toDate") LocalDateTime toDate, Pageable pageable);

    /**
     * Loads an expense and locks its row for the rest of the transaction.
     *
     * <p><b>Precondition:</b> Called inside a transaction.</p>
     * <p><b>Postcondition:</b> Other transactions that lock the same expense wait until this one
     * ends.</p>
     *
     * @param id expense ID
     * @return the expense, row-locked until commit
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from ExpenseRequest e where e.id=:id")
    Optional<ExpenseRequest> lockById(@Param("id") Long id);

    /**
     * Budget held by an event: every non-rejected event expense, drafts included.
     *
     * <p><b>Precondition:</b> eventId is non-null.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @param eventId event ID
     * @param excludeId expense to ignore, may be null
     * @return the reserved total, zero if none
     */
    @Query("select coalesce(sum(e.amount), 0) from ExpenseRequest e where e.eventId=:eventId and e.type=com.fintech.orgwise.expense.entity.ExpenseType.EVENT_EXPENSE and e.status<>com.fintech.orgwise.expense.entity.ExpenseStatus.REJECTED and (:excludeId is null or e.id<>:excludeId)")
    BigDecimal sumBudgetReservedByEvent(@Param("eventId") Long eventId, @Param("excludeId") Long excludeId);

    /**
     * Sums every request linked to an event.
     *
     * <p><b>Precondition:</b> eventId is non-null.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @param eventId event ID
     * @return total of all requests for the event
     */
    @Query("select coalesce(sum(e.amount), 0) from ExpenseRequest e where e.eventId=:eventId")
    BigDecimal sumRequestedByEvent(@Param("eventId") Long eventId);

    /**
     * Sums an event's requests that have one of the given statuses.
     *
     * <p><b>Precondition:</b> eventId is non-null and statuses is non-empty.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @param eventId event ID
     * @param statuses statuses to include
     * @return their total
     */
    @Query("select coalesce(sum(e.amount), 0) from ExpenseRequest e where e.eventId=:eventId and e.status in :statuses")
    BigDecimal sumByEventAndStatuses(@Param("eventId") Long eventId, @Param("statuses") Collection<ExpenseStatus> statuses);

    /**
     * Sums every request in the organization.
     *
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @return total of all requests
     */
    @Query("select coalesce(sum(e.amount), 0) from ExpenseRequest e")
    BigDecimal sumAllRequested();

    /**
     * Sums every request that has one of the given statuses.
     *
     * <p><b>Precondition:</b> statuses is non-empty.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @param statuses statuses to include
     * @return their total
     */
    @Query("select coalesce(sum(e.amount), 0) from ExpenseRequest e where e.status in :statuses")
    BigDecimal sumByStatuses(@Param("statuses") Collection<ExpenseStatus> statuses);

    /**
     * Sums every request of one type.
     *
     * <p><b>Precondition:</b> type is non-null.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @param type expense type
     * @return total for that type
     */
    @Query("select coalesce(sum(e.amount), 0) from ExpenseRequest e where e.type=:type")
    BigDecimal sumByType(@Param("type") ExpenseType type);

    /**
     * Sums event expenses of one size class.
     *
     * <p><b>Precondition:</b> level is non-null.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @param level size class
     * @return total of event expenses in that class
     */
    @Query("select coalesce(sum(e.amount), 0) from ExpenseRequest e where e.type=com.fintech.orgwise.expense.entity.ExpenseType.EVENT_EXPENSE and e.level=:level")
    BigDecimal sumByLevel(@Param("level") ExpenseLevel level);
}
