package com.fintech.orgwise.identity.dto;

/**
 * Result of a successful login or registration.
 *
 * @param token            compact JWT for the {@code Authorization} header
 * @param tokenType        always {@code Bearer}
 * @param expiresInSeconds lifetime of the token
 * @param officer          the signed-in officer
 */
public record LoginResponseDTO(String token, String tokenType, long expiresInSeconds, OfficerDTO officer) {
}
