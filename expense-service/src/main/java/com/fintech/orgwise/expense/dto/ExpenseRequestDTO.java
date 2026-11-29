package com.fintech.orgwise.expense.dto;

import com.fintech.orgwise.expense.entity.ExpenseType;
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
public record ExpenseRequestDTO(
        @NotNull(message = "type is required") ExpenseType type,
        @NotBlank(message = "description is required") @Size(max = 500, message = "description must be at most 500 characters") String description,
        @NotNull(message = "amount is required") @DecimalMin(value = "0.01", message = "amount must be at least 0.01")
        @Digits(integer = 13, fraction = 2, message = "amount allows at most 2 decimal places") BigDecimal amount,
        Long eventId) {
}
