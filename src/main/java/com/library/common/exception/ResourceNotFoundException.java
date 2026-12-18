package com.library.common.exception;

/**
 * Thrown when a requested domain resource does not exist.
 */
public class ResourceNotFoundException extends LibraryException {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
