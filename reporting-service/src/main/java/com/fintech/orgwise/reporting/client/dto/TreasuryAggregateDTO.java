package com.fintech.orgwise.reporting.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.util.List;

/**
 * Fields of Treasury's internal aggregate used by the reports.
 *
 * @param balance current treasury balance
 * @param currency ISO-4217 code for all amounts
 * @param totalDisbursed organization-wide completed transfers
 * @param byEvent completed transfer totals grouped by event ID
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@Schema(description = "Treasury aggregate read from treasury-service")
public record TreasuryAggregateDTO(
        @Schema(description = "Current treasury balance", example = "250000.00") BigDecimal balance,
        @Schema(description = "ISO-4217 code for all amounts", example = "PHP") String currency,
        @Schema(description = "Organization-wide completed transfers", example = "60000.00") BigDecimal totalDisbursed,
        @Schema(description = "Completed transfer totals grouped by event ID") List<EventDisbursement> byEvent) {

    /**
     * @param eventId event linked to the completed transfers
     * @param totalDisbursed completed transfer amount for that event
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    @Schema(description = "Completed transfer total for one event")
    public record EventDisbursement(
            @Schema(description = "Event linked to the completed transfers", example = "42") Long eventId,
            @Schema(description = "Completed transfer amount for that event", example = "9000.00") BigDecimal totalDisbursed) {
    }
}
