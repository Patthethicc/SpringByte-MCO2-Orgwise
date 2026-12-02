package com.fintech.orgwise.expense.dto;

import com.fintech.orgwise.expense.entity.ExpenseType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

/**
 * Draft input.
 *
 * @param type        expense kind
 * @param description what the money is for
 * @param amount      amount in PHP
 * @param eventId     event, required for event expenses
 */
@Schema(description = "Body used to create or update an expense draft")
public record ExpenseRequestDTO(
        @Schema(description = "Expense kind", example = "EVENT") @NotNull(message = "type is required") ExpenseType type,
        @Schema(description = "What the money is for", example = "Venue rental", maxLength = 500) @NotBlank(message = "description is required") @Size(max = 500, message = "description must be at most 500 characters") String description,
        @Schema(description = "Amount in PHP, at least 0.01", example = "1500.00") @NotNull(message = "amount is required") @DecimalMin(value = "0.01", message = "amount must be at least 0.01")
        @Digits(integer = 13, fraction = 2, message = "amount allows at most 2 decimal places") BigDecimal amount,
        @Schema(description = "Event to charge; required for event expenses", example = "42") Long eventId) {
}
