package com.fintech.orgwise.common.security;

/**
 * The authenticated caller, built from the JWT claims {@code sub}, {@code role} and
 * {@code officerId}.
 *
 * @param officerId officer ID in identity-service ({@code null} for service tokens)
 * @param username  JWT subject
 * @param role      role name without the {@code ROLE_} prefix
 */
public record JwtPrincipal(Long officerId, String username, String role) {

    /**
     * Checks whether this principal has any of the given roles. Comparison is case-insensitive
     * and accepts names with or without the {@code ROLE_} prefix.
     *
     * @param candidates role names to accept
     * @return {@code true} if this principal has one of them
     */
    public boolean hasAnyRole(String... candidates) {
        if (candidates == null || role == null) {
            return false;
        }
        for (String candidate : candidates) {
            if (candidate == null) {
                continue;
            }
            String normalised = candidate.startsWith("ROLE_") ? candidate.substring("ROLE_".length()) : candidate;
            if (normalised.equalsIgnoreCase(role)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public String toString() {
        return username;
    }
}
