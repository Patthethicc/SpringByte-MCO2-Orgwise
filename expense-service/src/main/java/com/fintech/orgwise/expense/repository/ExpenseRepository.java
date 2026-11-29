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

    /** @param id expense ID @param username owner @return the expense only if that user owns it */
    Optional<ExpenseRequest> findByIdAndRequesterUsername(Long id, String username);

    /** @param id expense ID @param username owner @return whether that user owns the expense */
    boolean existsByIdAndRequesterUsername(Long id, String username);

    /** @param eventId event ID @return whether any expense references the event */
    boolean existsByEventId(Long eventId);

    /** @param status status to match @return matching expenses, oldest first */
    List<ExpenseRequest> findByStatusOrderByCreatedAtAsc(ExpenseStatus status);

    /**
     * Filtered search; a null argument disables that filter. {@code toDate} is exclusive.
     * @param owner owner
     * @param type type filter
     * @param eventId event ID
     * @param status status to match
     * @param level level filter
     * @param fromDate first creation date
     * @param toDate last creation date
     * @param pageable pageable
     */
    @Query("select e from ExpenseRequest e where (:owner is null or e.requesterUsername=:owner) and (:type is null or e.type=:type) and (:eventId is null or e.eventId=:eventId) and (:status is null or e.status=:status) and (:level is null or e.level=:level) and (:fromDate is null or e.createdAt>=:fromDate) and (:toDate is null or e.createdAt<:toDate)")
    Page<ExpenseRequest> search(@Param("owner") String owner, @Param("type") ExpenseType type, @Param("eventId") Long eventId, @Param("status") ExpenseStatus status, @Param("level") ExpenseLevel level, @Param("fromDate") LocalDateTime fromDate, @Param("toDate") LocalDateTime toDate, Pageable pageable);

    /** @param id expense ID @return the expense, row-locked until commit */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from ExpenseRequest e where e.id=:id")
    Optional<ExpenseRequest> lockById(@Param("id") Long id);

    /**
     * Budget held by an event: every non-rejected event expense, drafts included.
     * @param eventId event ID
     * @param excludeId expense to ignore, may be null
     */
    @Query("select coalesce(sum(e.amount), 0) from ExpenseRequest e where e.eventId=:eventId and e.type=com.fintech.orgwise.expense.entity.ExpenseType.EVENT_EXPENSE and e.status<>com.fintech.orgwise.expense.entity.ExpenseStatus.REJECTED and (:excludeId is null or e.id<>:excludeId)")
    BigDecimal sumBudgetReservedByEvent(@Param("eventId") Long eventId, @Param("excludeId") Long excludeId);

    /** @param eventId event ID @return total of all requests for the event */
    @Query("select coalesce(sum(e.amount), 0) from ExpenseRequest e where e.eventId=:eventId")
    BigDecimal sumRequestedByEvent(@Param("eventId") Long eventId);

    /** @param eventId event ID @param statuses statuses to include @return their total */
    @Query("select coalesce(sum(e.amount), 0) from ExpenseRequest e where e.eventId=:eventId and e.status in :statuses")
    BigDecimal sumByEventAndStatuses(@Param("eventId") Long eventId, @Param("statuses") Collection<ExpenseStatus> statuses);

    /** @return total of all requests */
    @Query("select coalesce(sum(e.amount), 0) from ExpenseRequest e")
    BigDecimal sumAllRequested();

    /** @param statuses statuses to include @return their total */
    @Query("select coalesce(sum(e.amount), 0) from ExpenseRequest e where e.status in :statuses")
    BigDecimal sumByStatuses(@Param("statuses") Collection<ExpenseStatus> statuses);

    /** @param type expense type @return total for that type */
    @Query("select coalesce(sum(e.amount), 0) from ExpenseRequest e where e.type=:type")
    BigDecimal sumByType(@Param("type") ExpenseType type);

    /** @param level size class @return total of event expenses in that class */
    @Query("select coalesce(sum(e.amount), 0) from ExpenseRequest e where e.type=com.fintech.orgwise.expense.entity.ExpenseType.EVENT_EXPENSE and e.level=:level")
    BigDecimal sumByLevel(@Param("level") ExpenseLevel level);
}
