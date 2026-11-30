package com.fintech.orgwise.expense.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

/**
 * Treasury's disburse or revert command.
 *
 * @param transferReference   idempotency key
 * @param amount              amount moved
 * @param disbursedById       finance head ID, null for system calls
 * @param disbursedByUsername who ran the transfer
 */
public record DisbursementCommandDTO(
        @NotBlank(message = "transferReference is required") @Size(max = 100, message = "transferReference is too long") String transferReference,
        @NotNull(message = "amount is required") BigDecimal amount,
        Long disbursedById,
        String disbursedByUsername) {
}
