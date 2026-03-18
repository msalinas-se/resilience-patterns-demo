package com.example.resilience.exception;

/**
 * Permanent failure — retrying won't help.
 * Examples: 400 Bad Request, 404 Not Found, invalid data.
 */
public class PermanentException extends RuntimeException {
    public PermanentException(String message) {
        super(message);
    }
}
