package com.devconnect.DevConnect.exception;

/**
 * Thrown when creating or updating a resource violates uniqueness rules (HTTP 409 Conflict).
 */
public class DuplicateResourceException extends RuntimeException {

    public DuplicateResourceException(String message) {
        super(message);
    }
}
