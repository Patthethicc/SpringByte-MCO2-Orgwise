package com.fintech.orgwise.event.exception;

/**
 * Requested event does not exist.
 */
public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
