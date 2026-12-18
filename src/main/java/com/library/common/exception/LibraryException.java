package com.library.common.exception;

/**
 * Root runtime exception for all library domain and business rule errors.
 */
public abstract class LibraryException extends RuntimeException {

    protected LibraryException(String message) {
        super(message);
    }

    protected LibraryException(String message, Throwable cause) {
        super(message, cause);
    }
}
