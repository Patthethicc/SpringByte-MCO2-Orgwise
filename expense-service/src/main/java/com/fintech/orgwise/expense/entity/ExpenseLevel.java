package com.fintech.orgwise.expense.entity;

import io.swagger.v3.oas.annotations.media.Schema;

/** Size class of an event expense. */
@Schema(description = "Size class of an event expense")
public enum ExpenseLevel {
    @Schema(description = "Below the finance-head threshold") MINOR,
    @Schema(description = "At or above the finance-head threshold") MAJOR
}
