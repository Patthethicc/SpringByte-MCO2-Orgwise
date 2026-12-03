package com.fintech.orgwise.expense.client;

import com.fintech.orgwise.common.exception.ResourceNotFoundException;
import feign.FeignException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

/**
 * Returns null on an outage so the caller can use the JWT. A real answer from identity-service
 * (unknown officer, refused credentials) is never replaced by the fallback.
 */
@Component
public class IdentityClientFallbackFactory implements FallbackFactory<IdentityClient> {

    private static final Logger log = LoggerFactory.getLogger(IdentityClientFallbackFactory.class);

    /**
     * Builds the fallback for identity-service calls. Real answers (404, 401, 403) are kept; an
     * outage returns null so the caller can rely on the verified JWT.
     *
     * <p><b>Precondition:</b> cause is non-null.</p>
     * <p><b>Postcondition:</b> No state changes; the outage is logged at WARN when the returned
     * client is called.</p>
     *
     * @param cause the failure that triggered the fallback
     * @return a client that throws for real answers and returns null for an outage
     */
    @Override
    public IdentityClient create(Throwable cause) {
        return username -> {
            if (cause instanceof FeignException.NotFound) {
                throw new ResourceNotFoundException("Officer not found");
            }
            if (cause instanceof FeignException.Unauthorized || cause instanceof FeignException.Forbidden) {
                throw new AccessDeniedException("Identity service refused the caller");
            }
            log.warn("identity-service unavailable, using JWT data: {}", String.valueOf(cause));
            return null;
        };
    }
}
