package com.fintech.orgwise.expense.dto;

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
public record EventExpenseAggregateDTO(Long eventId, BigDecimal reserved, BigDecimal requested,
                                       BigDecimal approved, BigDecimal disbursed) {
}
