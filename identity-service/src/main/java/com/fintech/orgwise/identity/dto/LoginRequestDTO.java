package com.fintech.orgwise.identity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/**
 * Login credentials.
 *
 * @param username login name
 * @param password raw password, checked against the stored BCrypt hash
 */
@Schema(description = "Login credentials")
public record LoginRequestDTO(
        @Schema(description = "Login name", example = "j.dela.cruz") @NotBlank(message = "Username is required") String username,
        @Schema(description = "Raw password", example = "s3cret-pass") @NotBlank(message = "Password is required") String password) {
}
