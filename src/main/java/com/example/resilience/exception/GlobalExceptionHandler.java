package com.example.resilience.exception;

import io.github.resilience4j.bulkhead.BulkheadFullException;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.ratelimiter.RequestNotPermitted;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(CallNotPermittedException.class)
    public ProblemDetail handleCircuitOpen(CallNotPermittedException ex) {
        log.warn("Circuit breaker blocked call: {}", ex.getMessage());
        ProblemDetail problem = ProblemDetail.forStatus(HttpStatus.SERVICE_UNAVAILABLE);
        problem.setTitle("Circuit Breaker OPEN");
        problem.setDetail("Service is temporarily unavailable. Circuit breaker is protecting the system.");
        problem.setProperty("pattern", "CIRCUIT_BREAKER");
        problem.setProperty("timestamp", Instant.now());
        return problem;
    }

    @ExceptionHandler(BulkheadFullException.class)
    public ProblemDetail handleBulkheadFull(BulkheadFullException ex) {
        log.warn("Bulkhead full: {}", ex.getMessage());
        ProblemDetail problem = ProblemDetail.forStatus(HttpStatus.TOO_MANY_REQUESTS);
        problem.setTitle("Bulkhead Full");
        problem.setDetail("Too many concurrent requests. The system is at capacity for this service.");
        problem.setProperty("pattern", "BULKHEAD");
        problem.setProperty("timestamp", Instant.now());
        return problem;
    }

    @ExceptionHandler(RequestNotPermitted.class)
    public ProblemDetail handleRateLimitExceeded(RequestNotPermitted ex) {
        log.warn("Rate limit exceeded: {}", ex.getMessage());
        ProblemDetail problem = ProblemDetail.forStatus(HttpStatus.TOO_MANY_REQUESTS);
        problem.setTitle("Rate Limit Exceeded");
        problem.setDetail("Too many requests. Please slow down and try again later.");
        problem.setProperty("pattern", "RATE_LIMITER");
        problem.setProperty("timestamp", Instant.now());
        return problem;
    }

    @ExceptionHandler(TransientException.class)
    public ProblemDetail handleTransient(TransientException ex) {
        log.error("Transient error (all retries exhausted): {}", ex.getMessage());
        ProblemDetail problem = ProblemDetail.forStatus(HttpStatus.SERVICE_UNAVAILABLE);
        problem.setTitle("Service Unavailable");
        problem.setDetail("Service failed after all retry attempts: " + ex.getMessage());
        problem.setProperty("pattern", "RETRY");
        problem.setProperty("timestamp", Instant.now());
        return problem;
    }

    @ExceptionHandler(PermanentException.class)
    public ProblemDetail handlePermanent(PermanentException ex) {
        log.error("Permanent error (no retry): {}", ex.getMessage());
        ProblemDetail problem = ProblemDetail.forStatus(HttpStatus.BAD_REQUEST);
        problem.setTitle("Permanent Error");
        problem.setDetail(ex.getMessage());
        problem.setProperty("pattern", "RETRY_SKIPPED");
        problem.setProperty("timestamp", Instant.now());
        return problem;
    }
}
