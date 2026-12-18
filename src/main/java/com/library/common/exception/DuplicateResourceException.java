package com.library.common.exception;

/**
 * Thrown when creating or updating a resource conflicts with an existing unique identifier.
 */
public class DuplicateResourceException extends LibraryException {

    public DuplicateResourceException(String message) {
        super(message);
    }
}
