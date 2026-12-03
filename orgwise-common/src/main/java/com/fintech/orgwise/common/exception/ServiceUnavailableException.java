package com.fintech.orgwise.common.exception;

/** A dependency is down and the request failed closed. Mapped to HTTP 503. */
public class ServiceUnavailableException extends RuntimeException {

    /**
     * <p><b>Precondition:</b> message says what is unavailable; nothing was changed before
     * throwing.</p>
     * <p><b>Postcondition:</b> The exception carries the message and maps to HTTP 503.</p>
     *
     * @param message what is unavailable and what the caller should do
     */
    public ServiceUnavailableException(String message) {
        super(message);
    }

    /**
     * <p><b>Precondition:</b> message says what is unavailable; nothing was changed before
     * throwing.</p>
     * <p><b>Postcondition:</b> The exception carries the message and cause and maps to HTTP
     * 503.</p>
     *
     * @param message what is unavailable and what the caller should do
     * @param cause   underlying failure
     */
    public ServiceUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
