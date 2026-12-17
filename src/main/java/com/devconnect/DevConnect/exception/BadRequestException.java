package com.devconnect.DevConnect.exception;

/**
 * Thrown when a client request supplies invalid input semantics (HTTP 400 Bad Request).
 */
public class BadRequestException extends RuntimeException {

    public BadRequestException(String message) {
        super(message);
    }
}
