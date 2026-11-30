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
     * @param identity identity-service client
     */
    public OfficerDirectory(IdentityClient identity) {
        this.identity = identity;
    }

    /**
     * @param caller verified token holder
     * @param role   role the action requires
     * @param denial message when the role does not match
     * @return the officer's display name (the username if identity-service is down)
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

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new AccessDeniedException(message);
        }
    }
}
