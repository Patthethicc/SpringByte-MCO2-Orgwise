package com.fintech.orgwise.treasury.exception;

/**
 * Thrown when a request is well-formed but breaks a treasury business rule, for example
 * disbursing an expense that is not {@code APPROVED} or was already paid (HTTP 409).
 */
public class BusinessRuleException extends RuntimeException {

    /**
     * <p><b>Precondition:</b> message is safe to show to the caller.</p>
     * <p><b>Postcondition:</b> The exception carries the message and maps to HTTP 409.</p>
     *
     * @param message human-readable description of the broken rule
     */
    public BusinessRuleException(String message) {
        super(message);
    }
}
