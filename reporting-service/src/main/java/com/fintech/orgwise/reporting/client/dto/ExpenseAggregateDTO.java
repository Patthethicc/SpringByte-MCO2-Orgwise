package com.fintech.orgwise.reporting.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;

/**
 * Expense amounts used to compute approved unpaid commitments.
 *
 * @param approved approved amount, including disbursed expenses
 * @param disbursed sum of expenses marked disbursed
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ExpenseAggregateDTO(BigDecimal approved, BigDecimal disbursed) {

    /**
     * @param eventId event linked to these expenses
     * @param approved approved amount, including disbursed expenses
     * @param disbursed sum of expenses marked disbursed
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record EventExpenseAggregate(Long eventId, BigDecimal approved, BigDecimal disbursed) {
    }
}
