package com.fintech.orgwise.event.security;

/**
 * Validated identity and authority claims.
 */
public record JwtPrincipal(
    Long officerId,
    String username,
    String role
) {}