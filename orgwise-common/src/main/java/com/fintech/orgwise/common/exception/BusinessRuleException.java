package com.fintech.orgwise.common.exception;

/** A request is well-formed but violates a business rule. Mapped to HTTP 409. */
public class BusinessRuleException extends RuntimeException {

    /**
     * @param message rule that was broken, shown to the caller
     */
    public BusinessRuleException(String message) {
        super(message);
    }

    /**
     * @param message rule that was broken, shown to the caller
     * @param cause   underlying failure
     */
    public BusinessRuleException(String message, Throwable cause) {
        super(message, cause);
    }
}
