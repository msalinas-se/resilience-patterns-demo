package com.example.resilience.client.notification;

import com.example.resilience.exception.TransientException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Random;

/**
 * Simulates a flaky external notification service (email/SMS).
 * Low-priority service — uses a tight bulkhead (max 5 concurrent calls).
 * Notifications failing should NOT affect core payment/inventory flows.
 */
@Slf4j
@Component
public class NotificationClient {

    private final Random random = new Random();
    private volatile int failureRate = 20;

    public void sendOrderConfirmation(String orderId, String email) {
        log.debug("Sending order confirmation — orderId={}, email={}", orderId, email);

        sleep(100 + random.nextInt(400));
        simulateFailure();

        log.info("Order confirmation sent — orderId={}, email={}", orderId, email);
    }

    public void sendPaymentAlert(String orderId, String status) {
        log.debug("Sending payment alert — orderId={}, status={}", orderId, status);

        sleep(80 + random.nextInt(300));
        simulateFailure();

        log.info("Payment alert sent — orderId={}, status={}", orderId, status);
    }

    private void simulateFailure() {
        if (random.nextInt(100) < failureRate) {
            throw new TransientException("Notification service SMTP relay timeout");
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
    }

    public int getFailureRate() {
        return failureRate;
    }
}
