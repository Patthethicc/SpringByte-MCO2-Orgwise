package com.fintech.orgwise.reporting.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;

/**
 * Report fields from Event's public DTO.
 *
 * @param id ID shared across the three sources
 * @param name display name
 * @param plannedBudget official event allocation
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record EventBudgetDTO(Long id, String name, BigDecimal plannedBudget) {
}
