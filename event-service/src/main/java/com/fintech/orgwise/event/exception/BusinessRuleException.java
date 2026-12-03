package com.fintech.orgwise.event.exception;

/**
 * A requested event change violates a domain invariant.
 */
public class BusinessRuleException extends RuntimeException {

    /**
     * Creates the exception.
     *
     * <p><b>Precondition:</b> message is safe to show to the caller.</p>
     * <p><b>Postcondition:</b> The exception carries the message and maps to HTTP 409.</p>
     *
     * @param message rule that was broken, shown to the caller
     */
    public BusinessRuleException(String message) {
        super(message);
    }
}