package com.fintech.orgwise.identity.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Login credentials.
 *
 * @param username login name
 * @param password raw password, checked against the stored BCrypt hash
 */
public record LoginRequestDTO(
        @NotBlank(message = "Username is required") String username,
        @NotBlank(message = "Password is required") String password) {
}
