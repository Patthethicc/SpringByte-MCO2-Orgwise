package com.fintech.orgwise.identity.dto;

import com.fintech.orgwise.identity.entity.Role;
import io.swagger.v3.oas.annotations.media.Schema;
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
@Schema(description = "Admin-only officer creation body; unlike public registration this accepts a role")
public record CreateOfficerRequestDTO(
        @Schema(description = "Login name, 3-30 letters, digits, dots, underscores or hyphens", example = "j.dela.cruz", maxLength = 30)
        @NotBlank(message = "Username is required")
        @Pattern(regexp = "^[a-zA-Z0-9._-]{3,30}$",
                message = "Username must be 3-30 letters, digits, dots, underscores or hyphens")
        String username,

        @Schema(description = "Raw password, 8-72 characters", example = "s3cret-pass", minLength = 8, maxLength = 72)
        @NotBlank(message = "Password is required")
        @Size(min = 8, max = 72, message = "Password must be 8-72 characters")
        String password,

        @Schema(description = "Display name", example = "Juan Dela Cruz", maxLength = 100)
        @NotBlank(message = "Full name is required")
        @Size(max = 100, message = "Full name must be at most 100 characters")
        String fullName,

        @Schema(description = "Unique email address", example = "juan@example.org", maxLength = 150)
        @NotBlank(message = "Email is required")
        @Email(message = "Email must be a valid address")
        @Size(max = 150, message = "Email must be at most 150 characters")
        String email,

        @Schema(description = "Initial role", example = "ASSOCIATE")
        @NotNull(message = "Role is required")
        Role role) {
}
