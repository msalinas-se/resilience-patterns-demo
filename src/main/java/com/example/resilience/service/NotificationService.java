package com.example.resilience.service;

import com.example.resilience.client.notification.NotificationClient;
import io.github.resilience4j.bulkhead.annotation.Bulkhead;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Notification service — low priority, fire-and-forget.
 *
 * Notable differences from PaymentService:
 *  - No Retry: notifications are best-effort, we don't block the main flow
 *  - Tight bulkhead (5 concurrent max): notifications don't deserve many threads
 *  - Fallback silently logs: a missed notification is acceptable, a missed payment is not
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationClient notificationClient;

    @CircuitBreaker(name = "notificationService", fallbackMethod = "notifyFallback")
    @Bulkhead(name = "notificationService")
    public void sendOrderConfirmation(String orderId, String email) {
        notificationClient.sendOrderConfirmation(orderId, email);
    }

    @CircuitBreaker(name = "notificationService", fallbackMethod = "alertFallback")
    @Bulkhead(name = "notificationService")
    public void sendPaymentAlert(String orderId, String status) {
        notificationClient.sendPaymentAlert(orderId, status);
    }

    @SuppressWarnings("unused")
    private void notifyFallback(String orderId, String email, Exception ex) {
        log.warn("Notification fallback (silently dropped) — orderId={}, reason={}", orderId, ex.getMessage());
        // Acceptable: log to a queue for later delivery instead of failing the order
    }

    @SuppressWarnings("unused")
    private void alertFallback(String orderId, String status, Exception ex) {
        log.warn("Payment alert fallback (silently dropped) — orderId={}, status={}", orderId, status);
    }
}
