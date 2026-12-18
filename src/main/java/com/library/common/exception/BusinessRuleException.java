package com.library.common.exception;

/**
 * Thrown when an operation violates a domain invariant or business rule.
 */
public class BusinessRuleException extends LibraryException {

    public BusinessRuleException(String message) {
        super(message);
    }
}
