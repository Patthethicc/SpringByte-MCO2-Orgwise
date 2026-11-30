package com.fintech.orgwise.reporting.dto;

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
public record FinancialSummaryDTO(BigDecimal treasuryBalance, String currency, BigDecimal totalPlannedBudget,
                                  BigDecimal totalDisbursed, BigDecimal totalReserved, List<EventAmounts> events,
                                  Instant generatedAt, boolean stale) {

    /** @return the same figures and generation time marked as stale */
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
    public record EventAmounts(long eventId, String eventName, BigDecimal plannedBudget,
                               BigDecimal disbursedAmount, BigDecimal reservedAmount) {
    }
}
