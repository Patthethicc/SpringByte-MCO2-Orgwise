package com.fintech.orgwise.reporting.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * A report for one event.
 *
 * @param eventId stable event ID
 * @param eventName name from Event
 * @param plannedBudget official allocation
 * @param disbursedAmount completed transfers for this event
 * @param reservedAmount approved unpaid expenses for this event
 * @param currency ISO-4217 currency code
 * @param generatedAt when this set of figures was assembled
 * @param stale whether a dependency failure required using a saved report
 */
@Schema(description = "Financial report for one event")
public record EventFinancialSummaryDTO(
        @Schema(description = "Stable event ID", example = "42") long eventId,
        @Schema(description = "Event name from event-service", example = "Annual General Assembly") String eventName,
        @Schema(description = "Official event allocation in PHP", example = "50000.00") BigDecimal plannedBudget,
        @Schema(description = "Completed transfers for this event", example = "9000.00") BigDecimal disbursedAmount,
        @Schema(description = "Approved unpaid expenses for this event", example = "6000.00") BigDecimal reservedAmount,
        @Schema(description = "ISO-4217 currency code", example = "PHP") String currency,
        @Schema(description = "When this set of figures was assembled", example = "2026-12-02T10:15:30Z") Instant generatedAt,
        @Schema(description = "Whether a dependency failure required using a saved report", example = "false") boolean stale) {

    /**
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> Returns a copy with stale set to true; this instance is
     * unchanged.</p>
     *
     * @return the same figures and generation time marked as stale
     */
    public EventFinancialSummaryDTO asStale() {
        return new EventFinancialSummaryDTO(eventId, eventName, plannedBudget, disbursedAmount, reservedAmount,
                currency, generatedAt, true);
    }
}
