package com.fintech.orgwise.expense.entity;

import io.swagger.v3.oas.annotations.media.Schema;

/** Lifecycle state of an expense request. */
@Schema(description = "Lifecycle state of an expense request")
public enum ExpenseStatus {
    @Schema(description = "Saved but not submitted") DRAFT,
    @Schema(description = "Waiting for the finance head") PENDING_FINANCE_APPROVAL,
    @Schema(description = "Waiting for the operations head") PENDING_OPERATIONS_APPROVAL,
    @Schema(description = "Waiting for the president") PENDING_PRESIDENT_APPROVAL,
    @Schema(description = "Approved and ready to be paid") APPROVED,
    @Schema(description = "Rejected; final") REJECTED,
    @Schema(description = "Paid by treasury") DISBURSED
}
