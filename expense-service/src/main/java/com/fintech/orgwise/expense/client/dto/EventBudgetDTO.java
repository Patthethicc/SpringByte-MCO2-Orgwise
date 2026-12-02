package com.fintech.orgwise.expense.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

/**
 * Event budget as returned by event-service.
 *
 * @param id ID
 * @param name name
 * @param plannedBudget event budget cap
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@Schema(description = "Event budget as returned by event-service")
public record EventBudgetDTO(
        @Schema(description = "Event ID", example = "42") Long id,
        @Schema(description = "Event name", example = "Annual General Assembly") String name,
        @Schema(description = "Event budget cap in PHP", example = "50000.00") BigDecimal plannedBudget) {
}
