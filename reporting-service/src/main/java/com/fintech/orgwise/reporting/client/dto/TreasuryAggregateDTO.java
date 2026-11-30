package com.fintech.orgwise.reporting.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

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
public record TreasuryAggregateDTO(BigDecimal balance, String currency, BigDecimal totalDisbursed,
                                   List<EventDisbursement> byEvent) {

    /**
     * @param eventId event linked to the completed transfers
     * @param totalDisbursed completed transfer amount for that event
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record EventDisbursement(Long eventId, BigDecimal totalDisbursed) {
    }
}
