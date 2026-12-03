package com.fintech.orgwise.event.exception;

/**
 * Requested event does not exist.
 */
public class ResourceNotFoundException extends RuntimeException {
    /**
     * Creates the exception.
     *
     * <p><b>Precondition:</b> message names the missing event.</p>
     * <p><b>Postcondition:</b> The exception carries the message and maps to HTTP 404.</p>
     *
     * @param message what was not found
     */
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
