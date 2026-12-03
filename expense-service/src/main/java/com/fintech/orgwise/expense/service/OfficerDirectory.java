package com.fintech.orgwise.expense.service;

import com.fintech.orgwise.common.exception.ResourceNotFoundException;
import com.fintech.orgwise.common.security.JwtPrincipal;
import com.fintech.orgwise.expense.client.IdentityClient;
import com.fintech.orgwise.expense.client.dto.OfficerSummaryDTO;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

/** Confirms the caller with identity-service, falling back to the JWT during an outage. */
@Component
public class OfficerDirectory {

    private final IdentityClient identity;

    /**
     * <p><b>Precondition:</b> identity is non-null.</p>
     * <p><b>Postcondition:</b> The component is ready to check officers.</p>
     *
     * @param identity identity-service client
     */
    public OfficerDirectory(IdentityClient identity) {
        this.identity = identity;
    }

    /**
     * Confirms that the caller holds the required role and is still active, using identity-service
     * when it is up and the verified JWT when it is not.
     *
     * <p><b>Precondition:</b> caller is authenticated; role and denial are non-null.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @param caller verified token holder
     * @param role   role the action requires
     * @param denial message when the role does not match
     * @return the officer's display name (the username if identity-service is down)
     * @throws AccessDeniedException if the role does not match
     * @throws ResourceNotFoundException if identity-service reports the officer as inactive
     */
    public String requireActive(JwtPrincipal caller, String role, String denial) {
        require(role.equals(caller.role()), denial);
        OfficerSummaryDTO officer = identity.getOfficer(caller.username());
        if (officer == null) {
            return caller.username();
        }
        if (!officer.active()) {
            throw new ResourceNotFoundException("Officer not found");
        }
        require(officer.role() != null && role.equals(officer.role().replaceFirst("^ROLE_", "")), denial);
        return officer.fullName() == null || officer.fullName().isBlank() ? caller.username() : officer.fullName();
    }

    /**
     * Fails with 403 when the caller's role does not match.
     *
     * <p><b>Precondition:</b> message is non-null.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @param condition check that must hold
     * @param message explanation for the caller
     * @throws AccessDeniedException if the condition is false
     */
    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new AccessDeniedException(message);
        }
    }
}
