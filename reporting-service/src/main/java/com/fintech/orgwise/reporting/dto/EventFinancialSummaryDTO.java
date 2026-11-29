package com.fintech.orgwise.reporting.dto;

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
public record EventFinancialSummaryDTO(long eventId, String eventName, BigDecimal plannedBudget,
                                       BigDecimal disbursedAmount, BigDecimal reservedAmount, String currency,
                                       Instant generatedAt, boolean stale) {

    /** @return the same figures and generation time marked as stale */
    public EventFinancialSummaryDTO asStale() {
        return new EventFinancialSummaryDTO(eventId, eventName, plannedBudget, disbursedAmount, reservedAmount,
                currency, generatedAt, true);
    }
}
