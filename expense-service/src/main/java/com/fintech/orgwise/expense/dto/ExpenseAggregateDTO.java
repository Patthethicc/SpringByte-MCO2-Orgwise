package com.fintech.orgwise.expense.dto;

import java.math.BigDecimal;

/**
 * Organization-wide expense totals for reporting-service.
 *
 * @param requested total requested
 * @param approved total approved, including disbursed
 * @param disbursed total disbursed
 * @param reimbursements total reimbursements
 * @param eventExpenses total event expenses
 * @param minorEventExpenses total minor event expenses
 * @param majorEventExpenses total major event expenses
 */
public record ExpenseAggregateDTO(BigDecimal requested, BigDecimal approved, BigDecimal disbursed,
                                  BigDecimal reimbursements, BigDecimal eventExpenses,
                                  BigDecimal minorEventExpenses, BigDecimal majorEventExpenses) {
}
