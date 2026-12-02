package com.fintech.orgwise.treasury.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 * Body of {@code POST /api/v1/transfers}: which approved expense to pay out.
 *
 * @param expenseId ID of an {@code APPROVED} expense in expense-service
 */
@Schema(description = "Body of the disburse request: which approved expense to pay out")
public record DisburseRequestDTO(
        @Schema(description = "ID of an APPROVED expense in expense-service", example = "1001")
        @NotNull(message = "expenseId is required")
        @Positive(message = "expenseId must be a positive number")
        Long expenseId) {
}
