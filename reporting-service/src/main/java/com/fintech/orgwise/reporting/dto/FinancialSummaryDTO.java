package com.fintech.orgwise.reporting.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * Organization-level report.
 *
 * @param treasuryBalance current cash balance
 * @param currency ISO-4217 currency code
 * @param totalPlannedBudget sum of reportable event allocations
 * @param totalDisbursed organization's completed payments from Treasury
 * @param totalReserved organization's approved unpaid amounts from Expense
 * @param events amounts grouped by event
 * @param generatedAt when this set of figures was assembled
 * @param stale whether a dependency failure required using a saved report
 */
@Schema(description = "Organization-level financial report")
public record FinancialSummaryDTO(
        @Schema(description = "Current cash balance", example = "250000.00") BigDecimal treasuryBalance,
        @Schema(description = "ISO-4217 currency code", example = "PHP") String currency,
        @Schema(description = "Sum of reportable event allocations", example = "120000.00") BigDecimal totalPlannedBudget,
        @Schema(description = "Organization's completed payments from Treasury", example = "60000.00") BigDecimal totalDisbursed,
        @Schema(description = "Organization's approved unpaid amounts from Expense", example = "25000.00") BigDecimal totalReserved,
        @Schema(description = "Amounts grouped by event") List<EventAmounts> events,
        @Schema(description = "When this set of figures was assembled", example = "2026-12-02T10:15:30Z") Instant generatedAt,
        @Schema(description = "Whether a dependency failure required using a saved report", example = "false") boolean stale) {

    /**
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> Returns a copy with stale set to true; this instance is
     * unchanged.</p>
     *
     * @return the same figures and generation time marked as stale
     */
    public FinancialSummaryDTO asStale() {
        return new FinancialSummaryDTO(treasuryBalance, currency, totalPlannedBudget,
                totalDisbursed, totalReserved, events, generatedAt, true);
    }

    /**
     * @param eventId stable event ID
     * @param eventName name from Event
     * @param plannedBudget official allocation
     * @param disbursedAmount completed transfers for this event
     * @param reservedAmount approved unpaid expenses for this event
     */
    @Schema(description = "Amounts for one event inside the organization report")
    public record EventAmounts(
            @Schema(description = "Stable event ID", example = "42") long eventId,
            @Schema(description = "Event name from event-service", example = "Annual General Assembly") String eventName,
            @Schema(description = "Official event allocation in PHP", example = "50000.00") BigDecimal plannedBudget,
            @Schema(description = "Completed transfers for this event", example = "9000.00") BigDecimal disbursedAmount,
            @Schema(description = "Approved unpaid expenses for this event", example = "6000.00") BigDecimal reservedAmount) {
    }
}
