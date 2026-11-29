package com.fintech.orgwise.expense.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Officer details as returned by identity-service.
 *
 * @param id ID
 * @param username username
 * @param fullName full name
 * @param role role name
 * @param active whether the account is active
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record OfficerSummaryDTO(Long id, String username, String fullName, String role, boolean active) {
}
