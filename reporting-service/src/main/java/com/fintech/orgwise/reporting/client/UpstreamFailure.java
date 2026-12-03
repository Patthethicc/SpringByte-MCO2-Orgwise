package com.fintech.orgwise.reporting.client;

import com.fintech.orgwise.common.exception.ResourceNotFoundException;
import com.fintech.orgwise.common.exception.ServiceUnavailableException;
import feign.FeignException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.server.ResponseStatusException;

import java.util.function.Predicate;

/** Distinguishes a dependency outage from a response that must fail the request. */
public final class UpstreamFailure implements Predicate<Throwable> {

    private static final Logger log = LoggerFactory.getLogger(UpstreamFailure.class);

    /**
     * Keeps unexpected redirects and client rejections from opening a dependency circuit.
     *
     * <p><b>Precondition:</b> None; cause may be null.</p>
     * <p><b>Postcondition:</b> No state changes; a true result keeps the failure from counting
     * against the circuit breaker.</p>
     *
     * @param cause Feign failure presented to Resilience4j
     * @return whether the failure represents a 3xx or 4xx response
     */
    @Override
    public boolean test(Throwable cause) {
        return cause instanceof FeignException failure && isRejectionStatus(failure.status());
    }

    /**
     * Allows snapshot fallback on transport, decoding, circuit or upstream server failures.
     *
     * <p><b>Precondition:</b> source is non-null; cause and eventId may be null.</p>
     * <p><b>Postcondition:</b> No state changes; outages are logged at WARN.</p>
     *
     * @param source name of the owning service
     * @param cause error from Feign or Resilience4j
     * @param eventId requested event ID for the authoritative lookup, or null for a collection
     * @return exception for the report service or shared exception handler
     */
    static RuntimeException translate(String source, Throwable cause, Long eventId) {
        if (cause instanceof FeignException failure) {
            int status = failure.status();
            if (status == 401) {
                return new BadCredentialsException("A report source rejected the caller's credentials");
            }
            if (status == 403) {
                return new AccessDeniedException("A report source denied the caller access");
            }
            if (status == 404 && eventId != null) {
                return new ResourceNotFoundException("Event " + eventId + " was not found");
            }
            if (isRejectionStatus(status)) {
                return new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                        "A report source returned an unexpected response");
            }
        }

        log.warn("Report dependency {} failed: {}", source, cause == null ? "unknown" : cause.getClass().getSimpleName());
        return new ServiceUnavailableException("A report source is unavailable. Please try again later.", cause);
    }

    /**
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @param status upstream HTTP status, or a negative value if it returned no response
     * @return true for an upstream redirect or client rejection
     */
    private static boolean isRejectionStatus(int status) {
        return status >= 300 && status < 500;
    }
}
