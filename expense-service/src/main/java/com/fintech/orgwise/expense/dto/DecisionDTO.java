package com.fintech.orgwise.expense.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

/**
 * A reviewer's decision.
 *
 * @param approve true to approve, false to reject
 * @param comment optional note
 */
@Schema(description = "A reviewer's approve or reject decision")
public record DecisionDTO(
        @Schema(description = "True to approve, false to reject", example = "true") @NotNull(message = "approve is required") Boolean approve,
        @Schema(description = "Optional reviewer note, at most 500 characters", example = "Within budget.") @Size(max = 500, message = "comment must be at most 500 characters") String comment) {
}
