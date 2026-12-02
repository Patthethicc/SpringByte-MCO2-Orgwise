package com.fintech.orgwise.expense.dto;

import io.swagger.v3.oas.annotations.media.Schema;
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
@Schema(description = "Treasury's disburse or revert command; the transfer reference is the idempotency key")
public record DisbursementCommandDTO(
        @Schema(description = "Treasury transfer reference; repeating the same reference must not change the expense twice", example = "TRF-2026-000123", maxLength = 100) @NotBlank(message = "transferReference is required") @Size(max = 100, message = "transferReference is too long") String transferReference,
        @Schema(description = "Amount moved in PHP", example = "1500.00") @NotNull(message = "amount is required") BigDecimal amount,
        @Schema(description = "Finance head officer ID; null for system calls", example = "7") Long disbursedById,
        @Schema(description = "Finance head username, or treasury-service for system calls", example = "finance.head") String disbursedByUsername) {
}
