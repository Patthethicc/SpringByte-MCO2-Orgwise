package com.fintech.orgwise.identity.dto;

import com.fintech.orgwise.identity.entity.Officer;
import com.fintech.orgwise.identity.entity.Role;
import io.swagger.v3.oas.annotations.media.Schema;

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
@Schema(description = "Officer data returned to the SPA and to internal callers; never includes the password hash")
public record OfficerDTO(
        @Schema(description = "Officer ID", example = "7") Long id,
        @Schema(description = "Login name", example = "j.dela.cruz") String username,
        @Schema(description = "Display name", example = "Juan Dela Cruz") String fullName,
        @Schema(description = "Email address", example = "juan@example.org") String email,
        @Schema(description = "Current role", example = "ASSOCIATE") Role role,
        @Schema(description = "Whether the account can sign in", example = "true") boolean active,
        @Schema(description = "When the account was created", example = "2026-01-10T08:30:00Z") Instant createdAt,
        @Schema(description = "When the account last changed", example = "2026-12-01T14:00:00Z") Instant updatedAt) {

    /**
     * Converts an officer entity to its public representation.
     *
     * <p><b>Precondition:</b> officer is non-null.</p>
     * <p><b>Postcondition:</b> No state changes; the DTO never contains the password hash.</p>
     *
     * @param officer entity to expose
     * @return the DTO, never including the password hash
     */
    public static OfficerDTO from(Officer officer) {
        return new OfficerDTO(officer.getId(), officer.getUsername(), officer.getFullName(), officer.getEmail(),
                officer.getRole(), officer.isActive(), officer.getCreatedAt(), officer.getUpdatedAt());
    }
}
