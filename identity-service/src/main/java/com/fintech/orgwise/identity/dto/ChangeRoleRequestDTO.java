package com.fintech.orgwise.identity.dto;

import com.fintech.orgwise.identity.entity.Role;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/**
 * Request body for changing an officer's role.
 *
 * @param role the new role
 */
@Schema(description = "Request body for changing an officer's role")
public record ChangeRoleRequestDTO(
        @Schema(description = "The new role", example = "FINANCE_HEAD") @NotNull(message = "Role is required") Role role) {
}
