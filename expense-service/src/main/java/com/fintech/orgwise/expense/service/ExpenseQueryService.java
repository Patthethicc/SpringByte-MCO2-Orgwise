package com.fintech.orgwise.expense.service;

import com.fintech.orgwise.common.dto.PageResponseDTO;
import com.fintech.orgwise.common.exception.ResourceNotFoundException;
import com.fintech.orgwise.common.security.JwtPrincipal;
import com.fintech.orgwise.expense.dto.*;
import com.fintech.orgwise.expense.entity.*;
import com.fintech.orgwise.expense.repository.ExpenseRepository;
import org.springframework.data.domain.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Read side: the approval queue search (from MCO1's AnalyticsService) and aggregates. */
@Service
@Transactional(readOnly = true)
public class ExpenseQueryService {

    private static final List<ExpenseStatus> APPROVED_OR_PAID = List.of(ExpenseStatus.APPROVED, ExpenseStatus.DISBURSED);

    private final ExpenseRepository expenses;

    /**
     * <p><b>Precondition:</b> expenses is non-null.</p>
     * <p><b>Postcondition:</b> The service is ready to answer queries.</p>
     *
     * @param expenses expense storage
     */
    public ExpenseQueryService(ExpenseRepository expenses) {
        this.expenses = expenses;
    }

    /**
     * Associates see only their own requests. Reviewers see only their current queue.
     *
     * <p><b>Precondition:</b> caller is authenticated.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @param caller authenticated caller
     * @param page zero-based page
     * @param size page size, 1 to 100
     * @param type type filter
     * @param eventId event ID
     * @param requester requester username filter
     * @param status status to match
     * @param level level filter
     * @param from first creation date
     * @param to last creation date
     * @return a page, newest first
     * @throws IllegalArgumentException if page, size or the date range is invalid
     * @throws AccessDeniedException if the role cannot search expenses
     */
    public PageResponseDTO<ExpenseResponseDTO> search(JwtPrincipal caller, int page, int size, ExpenseType type,
            Long eventId, String requester, ExpenseStatus status, ExpenseLevel level, LocalDate from, LocalDate to) {
        if (page < 0 || size < 1 || size > 100) {
            throw new IllegalArgumentException("Page must be nonnegative and size must be between 1 and 100");
        }
        if (from != null && to != null && to.isBefore(from)) {
            throw new IllegalArgumentException("toDate must be on or after fromDate");
        }
        boolean associate = "ASSOCIATE".equals(caller.role());
        ExpenseStatus stage = switch (caller.role()) {
            case "ASSOCIATE" -> status;
            case "FINANCE_HEAD" -> ExpenseStatus.PENDING_FINANCE_APPROVAL;
            case "OPERATIONS_HEAD" -> ExpenseStatus.PENDING_OPERATIONS_APPROVAL;
            case "PRESIDENT" -> ExpenseStatus.PENDING_PRESIDENT_APPROVAL;
            default -> throw new AccessDeniedException("This role cannot search expenses");
        };
        String owner = associate ? caller.username() : requester == null || requester.isBlank() ? null : requester;
        return PageResponseDTO.from(expenses.search(owner, type, eventId, stage, level,
                        from == null ? null : from.atStartOfDay(),
                        to == null ? null : to.plusDays(1).atStartOfDay(),
                        PageRequest.of(page, size, Sort.by("createdAt").descending())),
                ExpenseResponseDTO::from);
    }

    /**
     * Computes organization-wide totals for reporting.
     *
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @return organization-wide totals
     */
    public ExpenseAggregateDTO totals() {
        return new ExpenseAggregateDTO(expenses.sumAllRequested(),
                expenses.sumByStatuses(APPROVED_OR_PAID),
                expenses.sumByStatuses(List.of(ExpenseStatus.DISBURSED)),
                expenses.sumByType(ExpenseType.REIMBURSEMENT),
                expenses.sumByType(ExpenseType.EVENT_EXPENSE),
                expenses.sumByLevel(ExpenseLevel.MINOR),
                expenses.sumByLevel(ExpenseLevel.MAJOR));
    }

    /**
     * Computes one event's totals for reporting.
     *
     * <p><b>Precondition:</b> eventId is non-null.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @param eventId event ID
     * @return totals for that event
     */
    public EventExpenseAggregateDTO eventTotals(Long eventId) {
        return new EventExpenseAggregateDTO(eventId, reserved(eventId),
                expenses.sumRequestedByEvent(eventId),
                expenses.sumByEventAndStatuses(eventId, APPROVED_OR_PAID),
                expenses.sumByEventAndStatuses(eventId, List.of(ExpenseStatus.DISBURSED)));
    }

    /**
     * Returns the budget an event's non-rejected event expenses reserve, drafts included.
     *
     * <p><b>Precondition:</b> eventId is non-null.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @param eventId event ID
     * @return reserved budget
     */
    public BigDecimal reserved(Long eventId) {
        return expenses.sumBudgetReservedByEvent(eventId, null);
    }

    /**
     * Checks whether any expense references an event.
     *
     * <p><b>Precondition:</b> eventId is non-null.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @param eventId event ID
     * @return whether any expense references it
     */
    public boolean existsForEvent(Long eventId) {
        return expenses.existsByEventId(eventId);
    }

    /**
     * Returns the internal view of one expense.
     *
     * <p><b>Precondition:</b> id is non-null.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @param id expense ID
     * @return the internal view
     * @throws ResourceNotFoundException if no expense has that ID
     */
    public ExpenseSnapshotDTO snapshot(Long id) {
        return expenses.findById(id).map(ExpenseSnapshotDTO::from)
                .orElseThrow(() -> new ResourceNotFoundException("Expense request not found"));
    }

    /**
     * Lists the internal views of expenses with one status, oldest first.
     *
     * <p><b>Precondition:</b> status is non-null.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @param status status to match
     * @return internal views, oldest first
     */
    public List<ExpenseSnapshotDTO> snapshotsByStatus(ExpenseStatus status) {
        return expenses.findByStatusOrderByCreatedAtAsc(status).stream().map(ExpenseSnapshotDTO::from).toList();
    }
}
