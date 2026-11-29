package com.fintech.orgwise.event.exception;

/**
 * A required downstream check could not be completed; sensitive operations fail closed.
 */
public class ServiceUnavailableException extends RuntimeException {

    public ServiceUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}