package com.fintech.orgwise.expense.dto;

import jakarta.validation.constraints.*;

/**
 * A reviewer's decision.
 *
 * @param approve true to approve, false to reject
 * @param comment optional note
 */
public record DecisionDTO(@NotNull(message = "approve is required") Boolean approve,
                          @Size(max = 500, message = "comment must be at most 500 characters") String comment) {
}
