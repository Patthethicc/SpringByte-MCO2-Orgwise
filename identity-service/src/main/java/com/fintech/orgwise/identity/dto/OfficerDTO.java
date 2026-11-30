package com.fintech.orgwise.identity.dto;

import com.fintech.orgwise.identity.entity.Officer;
import com.fintech.orgwise.identity.entity.Role;

import java.time.Instant;

/**
 * Officer data returned to the SPA and to internal callers.
 *
 * @param id        officer ID
 * @param username  login name
 * @param fullName  display name
 * @param email     email address
 * @param role      current role
 * @param active    whether the account can sign in
 * @param createdAt when the account was created
 * @param updatedAt when the account last changed
 */
public record OfficerDTO(Long id, String username, String fullName, String email, Role role, boolean active,
                         Instant createdAt, Instant updatedAt) {

    /**
     * @param officer entity to expose
     * @return the DTO, never including the password hash
     */
    public static OfficerDTO from(Officer officer) {
        return new OfficerDTO(officer.getId(), officer.getUsername(), officer.getFullName(), officer.getEmail(),
                officer.getRole(), officer.isActive(), officer.getCreatedAt(), officer.getUpdatedAt());
    }
}
