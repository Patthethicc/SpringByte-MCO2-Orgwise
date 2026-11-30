package com.fintech.orgwise.common.exception;

/** A dependency is down and the request failed closed. Mapped to HTTP 503. */
public class ServiceUnavailableException extends RuntimeException {

    /**
     * @param message what is unavailable and what the caller should do
     */
    public ServiceUnavailableException(String message) {
        super(message);
    }

    /**
     * @param message what is unavailable and what the caller should do
     * @param cause   underlying failure
     */
    public ServiceUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
