package com.fintech.orgwise.expense.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.swagger.v3.oas.annotations.media.Schema;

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
@Schema(description = "Officer details as returned by identity-service")
public record OfficerSummaryDTO(
        @Schema(description = "Officer ID", example = "7") Long id,
        @Schema(description = "Login name", example = "j.dela.cruz") String username,
        @Schema(description = "Display name", example = "Juan Dela Cruz") String fullName,
        @Schema(description = "Role name", example = "FINANCE_HEAD") String role,
        @Schema(description = "Whether the account can sign in", example = "true") boolean active) {
}
