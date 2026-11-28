package com.fintech.orgwise.identity.support;

import com.fintech.orgwise.identity.dto.OfficerDTO;
import com.fintech.orgwise.identity.entity.Officer;
import com.fintech.orgwise.identity.entity.Role;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;

/** Shared test data. */
public final class Fixtures {

    private Fixtures() {
    }

    /**
     * @param id       officer ID
     * @param username login name
     * @param role     role
     * @return an active officer entity with that ID
     */
    public static Officer officer(long id, String username, Role role) {
        Officer officer = new Officer(username, "hash", "Ana Reyes", username + "@example.com", role);
        ReflectionTestUtils.setField(officer, "id", id);
        return officer;
    }

    /**
     * @param id       officer ID
     * @param username login name
     * @param role     role
     * @return the matching DTO
     */
    public static OfficerDTO dto(long id, String username, Role role) {
        return new OfficerDTO(id, username, "Ana Reyes", username + "@example.com", role, true,
                Instant.parse("2026-11-01T00:00:00Z"), Instant.parse("2026-11-01T00:00:00Z"));
    }
}
