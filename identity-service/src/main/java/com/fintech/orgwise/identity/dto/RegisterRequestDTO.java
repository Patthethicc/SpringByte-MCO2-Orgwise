package com.fintech.orgwise.identity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Public self-registration. The role is always {@code ASSOCIATE}; an admin promotes the officer
 * afterwards, so registration cannot be used to grant privileges.
 *
 * @param username login name
 * @param password raw password, at least 8 characters
 * @param fullName display name
 * @param email    unique email address
 */
@Schema(description = "Public self-registration body; the role is always ASSOCIATE")
public record RegisterRequestDTO(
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
        String email) {
}
