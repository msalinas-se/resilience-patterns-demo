package com.example.resilience.exception;

/**
 * Thrown when a call is rejected because the circuit breaker is OPEN.
 */
public class CircuitOpenException extends RuntimeException {
    public CircuitOpenException(String serviceName) {
        super("Circuit breaker is OPEN for service: " + serviceName + ". Calls are blocked until the circuit recovers.");
    }
}
