package com.fintech.orgwise.treasury.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * Read model served to reporting-service over {@code GET /api/v1/internal/treasury/aggregate}.
 *
 * @param balance            current treasury balance
 * @param currency           ISO-4217 code
 * @param totalDisbursed     sum of COMPLETED transfers
 * @param completedTransfers number of COMPLETED transfers
 * @param pendingTransfers   number of PENDING transfers
 * @param failedTransfers    number of FAILED transfers
 * @param byEvent            completed totals per event
 * @param generatedAt        when the aggregate was computed
 */
@Schema(description = "Treasury aggregate served to reporting-service")
public record TreasuryAggregateDTO(
        @Schema(description = "Current treasury balance in PHP", example = "250000.00") BigDecimal balance,
        @Schema(description = "ISO-4217 code", example = "PHP") String currency,
        @Schema(description = "Sum of COMPLETED transfers", example = "60000.00") BigDecimal totalDisbursed,
        @Schema(description = "Number of COMPLETED transfers", example = "40") long completedTransfers,
        @Schema(description = "Number of PENDING transfers", example = "2") long pendingTransfers,
        @Schema(description = "Number of FAILED transfers", example = "1") long failedTransfers,
        @Schema(description = "Completed totals per event") List<EventDisbursementDTO> byEvent,
        @Schema(description = "When the aggregate was computed", example = "2026-12-02T10:15:30Z") Instant generatedAt) {
}
