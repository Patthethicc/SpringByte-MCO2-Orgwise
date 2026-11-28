package com.fintech.orgwise.event.exception;

/**
 * A requested event change violates a domain invariant.
 */
public class BusinessRuleException extends RuntimeException {

    public BusinessRuleException(String message) {
        super(message);
    }
}