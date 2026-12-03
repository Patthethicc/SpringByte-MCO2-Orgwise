package com.fintech.orgwise.expense.client;

import com.fintech.orgwise.common.exception.ResourceNotFoundException;
import com.fintech.orgwise.common.exception.ServiceUnavailableException;
import feign.FeignException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

/** Fail-closed fallback: a budget that cannot be checked blocks the write. */
@Component
public class EventClientFallbackFactory implements FallbackFactory<EventClient> {

    private static final Logger log = LoggerFactory.getLogger(EventClientFallbackFactory.class);

    /**
     * Builds the fail-closed fallback for event-service calls. A 404 becomes "event not found"; any
     * other failure blocks the write.
     *
     * <p><b>Precondition:</b> cause is non-null.</p>
     * <p><b>Postcondition:</b> No state changes; the outage is logged at WARN when the returned
     * client is called.</p>
     *
     * @param cause the failure that triggered the fallback
     * @return a client that always throws ResourceNotFoundException or ServiceUnavailableException
     */
    @Override
    public EventClient create(Throwable cause) {
        return id -> {
            if (cause instanceof FeignException.NotFound) {
                throw new ResourceNotFoundException("Event not found");
            }
            log.warn("event-service call for event {} failed: {}", id, String.valueOf(cause));
            throw new ServiceUnavailableException(
                    "Event service is unavailable, so the budget could not be checked. Nothing was changed.");
        };
    }
}
