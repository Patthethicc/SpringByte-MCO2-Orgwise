package com.fintech.orgwise.identity.entity;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Locale;

/**
 * The roles an officer can hold. The same names appear in the JWT {@code role} claim and in the
 * {@code @PreAuthorize} rules of every service.
 */
@Schema(description = "Role an officer can hold")
public enum Role {

    /** Manages officer accounts and can see every report. */
    @Schema(description = "Manages officer accounts and can see every report") ADMIN,
    /** Owns events and the planned budget. */
    @Schema(description = "Owns events and the planned budget") PRESIDENT,
    /** Releases money from the treasury. */
    @Schema(description = "Releases money from the treasury") FINANCE_HEAD,
    /** First approval stage. */
    @Schema(description = "First approval stage") OPERATIONS_HEAD,
    /** Drafts and submits expense requests. */
    @Schema(description = "Drafts and submits expense requests") ASSOCIATE;

    /**
     * Parses a role name case-insensitively, accepting an optional {@code ROLE_} prefix.
     *
     * <p><b>Precondition:</b> None; blank or unknown values are rejected.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @param value role name from a query parameter or configuration
     * @return the matching role
     * @throws IllegalArgumentException if the value is blank or unknown
     */
    public static Role from(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Role is required");
        }
        String normalised = value.trim().toUpperCase(Locale.ROOT);
        if (normalised.startsWith("ROLE_")) {
            normalised = normalised.substring("ROLE_".length());
        }
        for (Role role : values()) {
            if (role.name().equals(normalised)) {
                return role;
            }
        }
        throw new IllegalArgumentException("Unknown role: " + value);
    }
}
