package com.fintech.orgwise.identity.support;

import com.fintech.orgwise.common.security.JwtUtil;

import java.time.Duration;

/** Mints JWTs signed with the test secret from {@code src/test/resources/application.yml}. */
public final class TestTokens {

    public static final String SECRET = "dGVzdC1vbmx5LXNlY3JldC1mb3ItaWRlbnRpdHktc2VydmljZS10ZXN0cyEhIQ==";

    private TestTokens() {
    }

    /**
     * @param username  subject
     * @param role      role claim
     * @param officerId officer ID claim
     * @return {@code "Bearer <jwt>"}
     */
    public static String bearer(String username, String role, Long officerId) {
        JwtUtil util = new JwtUtil(SECRET, Duration.ofHours(1), Duration.ofMinutes(5));
        return "Bearer " + util.generateToken(username, role, officerId);
    }

    /** @return an admin token for officer 1 */
    public static String admin() {
        return bearer("admin", "ADMIN", 1L);
    }

    /** @return an associate token for officer 7 */
    public static String associate() {
        return bearer("ana", "ASSOCIATE", 7L);
    }
}
