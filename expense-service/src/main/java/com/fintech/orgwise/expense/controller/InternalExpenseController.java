package com.fintech.orgwise.expense.controller;

import com.fintech.orgwise.expense.dto.*;
import com.fintech.orgwise.expense.entity.ExpenseStatus;
import com.fintech.orgwise.expense.service.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

/** Service-to-service endpoints returning raw DTOs. The gateway must block this path. */
@RestController
@RequestMapping("/api/v1/internal/expenses")
@Tag(name = "Internal expenses", description = "Service-to-service expense snapshots, disbursement commands and aggregates")
public class InternalExpenseController {

    private static final String MONEY = "hasAnyRole('FINANCE_HEAD','SERVICE')";
    private static final String REPORT_READ = "hasAnyRole('ADMIN','PRESIDENT','FINANCE_HEAD','SERVICE')";
    private static final String EVENT_USAGE = "hasAnyRole('PRESIDENT','FINANCE_HEAD','SERVICE')";

    private final ExpenseQueryService queries;
    private final DisbursementService disbursements;

    /**
     * Creates the controller.
     *
     * <p><b>Precondition:</b> Both arguments are non-null.</p>
     * <p><b>Postcondition:</b> The controller is ready to serve internal endpoints.</p>
     *
     * @param queries read service
     * @param disbursements disbursement service
     */
    public InternalExpenseController(ExpenseQueryService queries, DisbursementService disbursements) {
        this.queries = queries;
        this.disbursements = disbursements;
    }

    /**
     * GET /api/v1/internal/expenses/{id}: returns the raw snapshot treasury reads before paying.
     *
     * <p><b>Precondition:</b> The caller holds FINANCE_HEAD or SERVICE.</p>
     * <p><b>Postcondition:</b> No state changes; an unknown ID results in 404.</p>
     *
     * @param id expense ID
     * @return one expense
     */
    @GetMapping("/{id}")
    @PreAuthorize(MONEY)
    @Operation(summary = "Internal expense lookup by ID", description = "Returns the raw expense snapshot used by treasury-service.")
    public ExpenseSnapshotDTO get(@PathVariable Long id) {
        return queries.snapshot(id);
    }

    /**
     * GET /api/v1/internal/expenses?status=: lists raw snapshots with one status, for treasury's
     * approved queue.
     *
     * <p><b>Precondition:</b> The caller holds FINANCE_HEAD or SERVICE.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @param status status to match
     * @return expenses with the given status
     */
    @GetMapping
    @PreAuthorize(MONEY)
    @Operation(summary = "List expenses by status", description = "Returns raw snapshots for the given status, e.g. APPROVED.")
    public List<ExpenseSnapshotDTO> byStatus(@RequestParam ExpenseStatus status) {
        return queries.snapshotsByStatus(status);
    }

    /**
     * POST /api/v1/internal/expenses/{id}/disburse: saga step 2, marks an approved expense as paid.
     *
     * <p><b>Precondition:</b> The caller holds FINANCE_HEAD or SERVICE; command passed bean
     * validation.</p>
     * <p><b>Postcondition:</b> The expense is DISBURSED with this transfer reference; repeating the
     * same reference changes nothing.</p>
     *
     * @param id expense ID
     * @param command treasury's command
     * @return the expense marked as paid
     */
    @PostMapping("/{id}/disburse")
    @PreAuthorize(MONEY)
    @Operation(summary = "Mark an expense as disbursed", description = "Called by treasury-service. The transfer reference is the idempotency key.")
    public ExpenseSnapshotDTO disburse(@PathVariable Long id, @Valid @RequestBody DisbursementCommandDTO command) {
        return disbursements.disburse(id, command);
    }

    /**
     * POST /api/v1/internal/expenses/{id}/revert-disburse: saga compensation, undoes a
     * disbursement.
     *
     * <p><b>Precondition:</b> The caller holds FINANCE_HEAD or SERVICE; command passed bean
     * validation.</p>
     * <p><b>Postcondition:</b> An expense paid by this reference is APPROVED again, and the
     * reference can never disburse it later.</p>
     *
     * @param id expense ID
     * @param command treasury's command
     * @return the expense after compensation
     */
    @PostMapping("/{id}/revert-disburse")
    @PreAuthorize(MONEY)
    @Operation(summary = "Revert a disbursement", description = "Compensating command used when the treasury saga fails after payment.")
    public ExpenseSnapshotDTO revert(@PathVariable Long id, @Valid @RequestBody DisbursementCommandDTO command) {
        return disbursements.revert(id, command);
    }

    /**
     * Called by event-service before it lowers a budget.
     *
     * <p><b>Precondition:</b> The caller holds PRESIDENT, FINANCE_HEAD or SERVICE.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @param eventId event ID
     * @return budget reserved by the event's non-rejected event expenses, as a bare number
     */
    @GetMapping("/reserved-amount")
    @PreAuthorize(EVENT_USAGE)
    @Operation(summary = "Get the reserved amount for an event", description = "Used by event-service before lowering or deleting an event budget.")
    public BigDecimal reservedAmount(@RequestParam Long eventId) {
        return queries.reserved(eventId);
    }

    /**
     * Called by event-service before it deletes an event.
     *
     * <p><b>Precondition:</b> The caller holds PRESIDENT, FINANCE_HEAD or SERVICE.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @param eventId event ID
     * @return whether any expense references the event, as a bare boolean
     */
    @GetMapping("/exists")
    @PreAuthorize(EVENT_USAGE)
    @Operation(summary = "Check whether an event has expenses", description = "Used by event-service before deleting an event.")
    public boolean exists(@RequestParam Long eventId) {
        return queries.existsForEvent(eventId);
    }

    /**
     * GET /api/v1/internal/expenses/aggregates: organization-wide totals for reporting-service.
     *
     * <p><b>Precondition:</b> The caller holds ADMIN, PRESIDENT, FINANCE_HEAD or SERVICE.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @return organization-wide totals
     */
    @GetMapping("/aggregates")
    @PreAuthorize(REPORT_READ)
    @Operation(summary = "Get organization-wide expense aggregates", description = "Used by reporting-service.")
    public ExpenseAggregateDTO aggregates() {
        return queries.totals();
    }

    /**
     * GET /api/v1/internal/expenses/aggregates/events/{eventId}: totals for one event, for
     * reporting-service.
     *
     * <p><b>Precondition:</b> The caller holds ADMIN, PRESIDENT, FINANCE_HEAD or SERVICE.</p>
     * <p><b>Postcondition:</b> No state changes; an event with no expenses returns zero totals.</p>
     *
     * @param eventId event ID
     * @return totals of one event
     */
    @GetMapping("/aggregates/events/{eventId}")
    @PreAuthorize(REPORT_READ)
    @Operation(summary = "Get expense aggregates for one event", description = "Used by reporting-service.")
    public EventExpenseAggregateDTO eventAggregates(@PathVariable Long eventId) {
        return queries.eventTotals(eventId);
    }
}
