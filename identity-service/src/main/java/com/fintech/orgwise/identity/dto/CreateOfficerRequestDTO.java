package com.fintech.orgwise.identity.dto;

import com.fintech.orgwise.identity.entity.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Admin-only officer creation. Unlike public registration this accepts a role.
 *
 * @param username login name
 * @param password raw password, at least 8 characters
 * @param fullName display name
 * @param email    unique email address
 * @param role     initial role
 */
public record CreateOfficerRequestDTO(
        @NotBlank(message = "Username is required")
        @Pattern(regexp = "^[a-zA-Z0-9._-]{3,30}$",
                message = "Username must be 3-30 letters, digits, dots, underscores or hyphens")
        String username,

        @NotBlank(message = "Password is required")
        @Size(min = 8, max = 72, message = "Password must be 8-72 characters")
        String password,

        @NotBlank(message = "Full name is required")
        @Size(max = 100, message = "Full name must be at most 100 characters")
        String fullName,

        @NotBlank(message = "Email is required")
        @Email(message = "Email must be a valid address")
        @Size(max = 150, message = "Email must be at most 150 characters")
        String email,

        @NotNull(message = "Role is required")
        Role role) {
}
