package com.fintech.orgwise.event.exception;

/**
 * A required downstream check could not be completed; sensitive operations fail closed.
 */
public class ServiceUnavailableException extends RuntimeException {

    /**
     * Creates the exception.
     *
     * <p><b>Precondition:</b> Nothing was changed before throwing.</p>
     * <p><b>Postcondition:</b> The exception carries the message and cause and maps to HTTP
     * 503.</p>
     *
     * @param message what is unavailable and what was left unchanged
     * @param cause underlying failure
     */
    public ServiceUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}