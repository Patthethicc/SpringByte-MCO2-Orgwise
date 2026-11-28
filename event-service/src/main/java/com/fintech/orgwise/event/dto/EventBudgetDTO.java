package com.fintech.orgwise.event.dto;

import java.math.BigDecimal;

/**
 * Minimal internal event snapshot consumed by expense-service.
 */
public record EventBudgetDTO(
    Long id,
    BigDecimal plannedBudget
) {}