package com.fintech.orgwise.treasury.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

/**
 * Completed disbursements for one event (part of {@link TreasuryAggregateDTO}).
 *
 * @param eventId       event ID in event-service
 * @param totalDisbursed sum of completed transfers
 * @param transferCount number of completed transfers
 */
@Schema(description = "Completed disbursements for one event")
public record EventDisbursementDTO(
        @Schema(description = "Event ID in event-service", example = "42") Long eventId,
        @Schema(description = "Sum of completed transfers", example = "9000.00") BigDecimal totalDisbursed,
        @Schema(description = "Number of completed transfers", example = "3") long transferCount) {
}
