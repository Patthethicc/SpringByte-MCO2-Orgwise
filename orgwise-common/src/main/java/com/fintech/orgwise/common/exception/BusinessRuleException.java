package com.fintech.orgwise.common.exception;

/** A request is well-formed but violates a business rule. Mapped to HTTP 409. */
public class BusinessRuleException extends RuntimeException {

    /**
     * <p><b>Precondition:</b> message describes the broken rule in words safe to show the
     * caller.</p>
     * <p><b>Postcondition:</b> The exception carries the message and maps to HTTP 409.</p>
     *
     * @param message rule that was broken, shown to the caller
     */
    public BusinessRuleException(String message) {
        super(message);
    }

    /**
     * <p><b>Precondition:</b> message describes the broken rule in words safe to show the
     * caller.</p>
     * <p><b>Postcondition:</b> The exception carries the message and cause and maps to HTTP
     * 409.</p>
     *
     * @param message rule that was broken, shown to the caller
     * @param cause   underlying failure
     */
    public BusinessRuleException(String message, Throwable cause) {
        super(message, cause);
    }
}
