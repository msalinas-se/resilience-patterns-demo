package com.example.resilience.exception;

/**
 * Transient failure — safe to retry.
 * Examples: timeout, 503, temporary network blip.
 */
public class TransientException extends RuntimeException {
    public TransientException(String message) {
        super(message);
    }

    public TransientException(String message, Throwable cause) {
        super(message, cause);
    }
}
