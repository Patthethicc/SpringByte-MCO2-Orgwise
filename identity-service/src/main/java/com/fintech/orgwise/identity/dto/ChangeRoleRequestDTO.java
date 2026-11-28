package com.fintech.orgwise.identity.dto;

import com.fintech.orgwise.identity.entity.Role;
import jakarta.validation.constraints.NotNull;

/**
 * Request body for changing an officer's role.
 *
 * @param role the new role
 */
public record ChangeRoleRequestDTO(@NotNull(message = "Role is required") Role role) {
}
