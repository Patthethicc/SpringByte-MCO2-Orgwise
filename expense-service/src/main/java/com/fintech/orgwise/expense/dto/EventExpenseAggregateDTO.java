package com.fintech.orgwise.expense.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

/**
 * Expense totals of one event.
 *
 * @param eventId linked event ID, may be null
 * @param reserved reserved budget
 * @param requested total requested
 * @param approved total approved, including disbursed
 * @param disbursed total disbursed
 */
@Schema(description = "Expense totals for a single event")
public record EventExpenseAggregateDTO(
        @Schema(description = "Linked event ID", example = "42") Long eventId,
        @Schema(description = "Budget reserved by non-rejected event expenses", example = "12000.00") BigDecimal reserved,
        @Schema(description = "Total requested", example = "18000.00") BigDecimal requested,
        @Schema(description = "Total approved, including disbursed", example = "15000.00") BigDecimal approved,
        @Schema(description = "Total disbursed", example = "9000.00") BigDecimal disbursed) {
}
