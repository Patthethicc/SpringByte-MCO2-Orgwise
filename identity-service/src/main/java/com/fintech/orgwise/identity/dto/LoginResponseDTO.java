package com.fintech.orgwise.identity.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Result of a successful login or registration.
 *
 * @param token            compact JWT for the {@code Authorization} header
 * @param tokenType        always {@code Bearer}
 * @param expiresInSeconds lifetime of the token
 * @param officer          the signed-in officer
 */
@Schema(description = "Result of a successful login or registration")
public record LoginResponseDTO(
        @Schema(description = "Compact JWT for the Authorization header", example = "eyJhbGciOiJIUzI1NiJ9...") String token,
        @Schema(description = "Always Bearer", example = "Bearer") String tokenType,
        @Schema(description = "Lifetime of the token in seconds", example = "28800") long expiresInSeconds,
        @Schema(description = "The signed-in officer") OfficerDTO officer) {
}
