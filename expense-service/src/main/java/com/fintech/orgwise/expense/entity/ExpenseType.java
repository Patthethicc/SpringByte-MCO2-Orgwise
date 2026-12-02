package com.fintech.orgwise.expense.entity;

import io.swagger.v3.oas.annotations.media.Schema;

/** Kind of expense request. */
@Schema(description = "Kind of expense request")
public enum ExpenseType {
    @Schema(description = "Reimbursement of money already spent by an officer") REIMBURSEMENT,
    @Schema(description = "Expense charged to an event budget") EVENT_EXPENSE
}
