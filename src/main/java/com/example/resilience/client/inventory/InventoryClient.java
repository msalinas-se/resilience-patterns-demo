package com.example.resilience.client.inventory;

import com.example.resilience.exception.TransientException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Random;

/**
 * Simulates a flaky external inventory service.
 * Higher failure rate than payment — demonstrates independent circuit breakers.
 */
@Slf4j
@Component
public class InventoryClient {

    private final Random random = new Random();
    private volatile int failureRate = 40;

    public InventoryResponse checkStock(String productId, int quantity) {
        log.debug("Checking inventory — productId={}, quantity={}", productId, quantity);

        sleep(30 + random.nextInt(200));
        simulateFailure();

        boolean available = random.nextBoolean();
        int stockLevel = available ? quantity + random.nextInt(100) : random.nextInt(quantity);

        log.debug("Inventory result — productId={}, available={}, stock={}", productId, available, stockLevel);
        return new InventoryResponse(productId, available, stockLevel, "WAREHOUSE-A");
    }

    public InventoryResponse reserveStock(String productId, int quantity, String orderId) {
        log.debug("Reserving stock — productId={}, qty={}, orderId={}", productId, quantity, orderId);

        sleep(50 + random.nextInt(300));
        simulateFailure();

        String reservationId = "RES-" + orderId + "-" + productId;
        log.info("Stock reserved — reservationId={}", reservationId);
        return new InventoryResponse(productId, true, quantity, "WAREHOUSE-A");
    }

    private void simulateFailure() {
        if (random.nextInt(100) < failureRate) {
            throw new TransientException("Inventory service unavailable — database connection pool exhausted");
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
        log.info("Inventory client failure rate set to {}%", this.failureRate);
    }

    public int getFailureRate() {
        return failureRate;
    }
}
