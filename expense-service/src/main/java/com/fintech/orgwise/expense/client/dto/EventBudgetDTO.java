package com.fintech.orgwise.expense.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;

/**
 * Event budget as returned by event-service.
 *
 * @param id ID
 * @param name name
 * @param plannedBudget event budget cap
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record EventBudgetDTO(Long id, String name, BigDecimal plannedBudget) {
}
