package com.fintech.orgwise.common.exception;

/** A requested resource does not exist. Mapped to HTTP 404 by {@link GlobalExceptionHandler}. */
public class ResourceNotFoundException extends RuntimeException {

    /**
     * @param message what was not found
     */
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
