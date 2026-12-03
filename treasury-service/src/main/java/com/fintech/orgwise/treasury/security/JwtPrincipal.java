package com.fintech.orgwise.treasury.security;

/**
 * The authenticated caller, built from JWT claims ({@code sub}, {@code role}, {@code officerId}).
 * Mirrors {@code com.fintech.orgwise.common.security.JwtPrincipal}.
 *
 * @param officerId officer ID in identity-service ({@code null} for service tokens)
 * @param username  JWT subject
 * @param role      role name without the {@code ROLE_} prefix
 */
public record JwtPrincipal(Long officerId, String username, String role) {

    /**
     * Checks whether this caller holds any of the given roles, ignoring case.
     *
     * <p><b>Precondition:</b> candidates and its elements are non-null.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @param candidates role names to accept
     * @return {@code true} if this principal has one of them
     */
    public boolean hasAnyRole(String... candidates) {
        for (String candidate : candidates) {
            if (candidate.equalsIgnoreCase(role)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Uses the username as the principal's text form, so logs show who is acting.
     *
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @return the JWT subject
     */
    @Override
    public String toString() {
        return username;
    }
}
