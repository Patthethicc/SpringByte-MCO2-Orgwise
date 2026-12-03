package com.fintech.orgwise.common.security;

/**
 * Role names shared by every service. The enum in identity-service persists these values; the
 * other services only ever see the string in the JWT {@code role} claim.
 */
public final class Roles {

    /** Manages officers and can see every report. */
    public static final String ADMIN = "ADMIN";
    /** Owns events and the planned budget. */
    public static final String PRESIDENT = "PRESIDENT";
    /** Releases money from the treasury. */
    public static final String FINANCE_HEAD = "FINANCE_HEAD";
    /** First approval stage. */
    public static final String OPERATIONS_HEAD = "OPERATIONS_HEAD";
    /** Drafts and submits expense requests. */
    public static final String ASSOCIATE = "ASSOCIATE";
    /** Internal token minted by a service for background work (no officer behind it). */
    public static final String SERVICE = "SERVICE";

    /**
     * Prevents instantiation of this constants holder.
     *
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> Never called.</p>
     */
    private Roles() {
    }
}
