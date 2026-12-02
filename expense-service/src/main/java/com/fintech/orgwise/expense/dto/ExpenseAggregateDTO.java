package com.fintech.orgwise.expense.dto;

import io.swagger.v3.oas.annotations.media.Schema;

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
@Schema(description = "Organization-wide expense totals used by reporting-service")
public record ExpenseAggregateDTO(
        @Schema(description = "Total requested", example = "100000.00") BigDecimal requested,
        @Schema(description = "Total approved, including disbursed", example = "80000.00") BigDecimal approved,
        @Schema(description = "Total disbursed", example = "60000.00") BigDecimal disbursed,
        @Schema(description = "Total reimbursements", example = "5000.00") BigDecimal reimbursements,
        @Schema(description = "Total event expenses", example = "70000.00") BigDecimal eventExpenses,
        @Schema(description = "Total minor event expenses", example = "20000.00") BigDecimal minorEventExpenses,
        @Schema(description = "Total major event expenses", example = "50000.00") BigDecimal majorEventExpenses) {
}
