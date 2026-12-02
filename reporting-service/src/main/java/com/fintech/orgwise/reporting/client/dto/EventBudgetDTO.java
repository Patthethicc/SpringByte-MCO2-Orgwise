package com.fintech.orgwise.reporting.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

/**
 * Report fields from Event's public DTO.
 *
 * @param id ID shared across the three sources
 * @param name display name
 * @param plannedBudget official event allocation
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@Schema(description = "Report fields read from event-service")
public record EventBudgetDTO(
        @Schema(description = "Event ID shared across the three sources", example = "42") Long id,
        @Schema(description = "Event display name", example = "Annual General Assembly") String name,
        @Schema(description = "Official event allocation in PHP", example = "50000.00") BigDecimal plannedBudget) {
}
