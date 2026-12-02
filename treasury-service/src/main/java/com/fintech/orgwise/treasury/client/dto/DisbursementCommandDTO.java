package com.fintech.orgwise.treasury.client.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

/**
 * Body sent to expense-service's {@code disburse} and {@code revert-disburse} internal
 * endpoints. {@code transferReference} is the idempotency key: repeating a call with the same
 * reference must not change the expense twice.
 *
 * @param transferReference   treasury transfer reference
 * @param amount              amount moved
 * @param disbursedById       finance head's officer ID (may be {@code null} for system calls)
 * @param disbursedByUsername finance head's username, or {@code treasury-service} for system calls
 */
@Schema(description = "Command sent to expense-service's disburse and revert-disburse endpoints")
public record DisbursementCommandDTO(
        @Schema(description = "Treasury transfer reference and idempotency key", example = "TRF-2026-000123") String transferReference,
        @Schema(description = "Amount moved in PHP", example = "1500.00") BigDecimal amount,
        @Schema(description = "Finance head's officer ID; null for system calls", example = "9") Long disbursedById,
        @Schema(description = "Finance head's username, or treasury-service for system calls", example = "finance.head") String disbursedByUsername) {
}
