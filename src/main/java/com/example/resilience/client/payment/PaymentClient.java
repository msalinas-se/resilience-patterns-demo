package com.example.resilience.client.payment;

import com.example.resilience.exception.PermanentException;
import com.example.resilience.exception.TransientException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Random;
import java.util.UUID;

/**
 * Simulates a flaky external payment gateway.
 *
 * Failure modes (configurable via failureRate):
 *  - TransientException  → retried by Resilience4j Retry
 *  - Slow response       → counted as "slow call" by Circuit Breaker
 *  - PermanentException  → NOT retried (invalid card, etc.)
 */
@Slf4j
@Component
public class PaymentClient {

    private final Random random = new Random();
    private volatile int failureRate = 30; // % of calls that fail (configurable at runtime)

    public PaymentResponse processPayment(String orderId, BigDecimal amount, String currency) {
        log.debug("Calling external payment gateway — orderId={}, amount={} {}", orderId, amount, currency);

        simulateLatency();
        simulateFailure(orderId);

        String transactionId = "TXN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        log.info("Payment processed — transactionId={}, orderId={}", transactionId, orderId);

        return new PaymentResponse(transactionId, orderId, amount, currency, "APPROVED");
    }

    private void simulateLatency() {
        int roll = random.nextInt(100);
        if (roll < 10) {
            // 10% chance of slow response (2.5s — above circuit breaker slow-call threshold)
            log.debug("Simulating slow payment response...");
            sleep(2500);
        } else {
            // Normal response: 50–300ms
            sleep(50 + random.nextInt(250));
        }
    }

    private void simulateFailure(String orderId) {
        // Permanent failure: invalid order IDs (retrying won't help)
        if (orderId != null && orderId.startsWith("INVALID")) {
            throw new PermanentException("Invalid order ID format: " + orderId);
        }

        int roll = random.nextInt(100);
        if (roll < failureRate) {
            log.warn("Simulating transient payment failure (roll={}, threshold={})", roll, failureRate);
            throw new TransientException("Payment gateway timeout — connection refused");
        }
    }

    private void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    public void setFailureRate(int rate) {
        this.failureRate = Math.max(0, Math.min(100, rate));
        log.info("Payment client failure rate set to {}%", this.failureRate);
    }

    public int getFailureRate() {
        return failureRate;
    }
}
