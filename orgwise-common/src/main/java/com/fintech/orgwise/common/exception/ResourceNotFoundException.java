package com.fintech.orgwise.common.exception;

/** A requested resource does not exist. Mapped to HTTP 404 by {@link GlobalExceptionHandler}. */
public class ResourceNotFoundException extends RuntimeException {

    /**
     * <p><b>Precondition:</b> message names the missing resource.</p>
     * <p><b>Postcondition:</b> The exception carries the message and maps to HTTP 404.</p>
     *
     * @param message what was not found
     */
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
