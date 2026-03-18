package com.example.resilience.service;

import com.example.resilience.client.payment.PaymentClient;
import com.example.resilience.client.payment.PaymentResponse;
import io.github.resilience4j.bulkhead.annotation.Bulkhead;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

/**
 * Demonstrates all four Resilience4j patterns stacked on a single service call.
 *
 * Execution order (outermost to innermost):
 *   RateLimiter → CircuitBreaker → Bulkhead → Retry → actual call
 *
 * This means:
 *  1. RateLimiter  — reject early if too many requests per second
 *  2. CircuitBreaker — reject if service is known to be failing (OPEN state)
 *  3. Bulkhead     — reject if too many concurrent calls in flight
 *  4. Retry        — retry transient failures before propagating up
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentClient paymentClient;

    @RateLimiter(name = "paymentService")
    @CircuitBreaker(name = "paymentService", fallbackMethod = "paymentFallback")
    @Bulkhead(name = "paymentService")
    @Retry(name = "paymentService")
    public PaymentResponse processPayment(String orderId, BigDecimal amount, String currency) {
        log.info("Processing payment — orderId={}, amount={} {}", orderId, amount, currency);
        return paymentClient.processPayment(orderId, amount, currency);
    }

    /**
     * Fallback is invoked when the circuit breaker is OPEN.
     * It receives the same parameters plus the exception that triggered it.
     *
     * Good practice: return a degraded but safe response (e.g., queue for async retry).
     */
    @SuppressWarnings("unused")
    private PaymentResponse paymentFallback(String orderId, BigDecimal amount, String currency, Exception ex) {
        log.warn("Payment fallback triggered — orderId={}, reason={}", orderId, ex.getMessage());
        // In production: publish to a dead-letter queue for async retry
        return new PaymentResponse(
            "PENDING-" + orderId,
            orderId,
            amount,
            currency,
            "PENDING_RETRY"
        );
    }
}
