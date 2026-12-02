package com.fintech.orgwise.event.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

/**
 * Minimal internal event snapshot consumed by expense-service.
 */
@Schema(description = "Minimal event budget snapshot returned to expense-service")
public record EventBudgetDTO(
    @Schema(description = "Event ID", example = "42") Long id,
    @Schema(description = "Official event allocation in PHP", example = "50000.00") BigDecimal plannedBudget
) {}
