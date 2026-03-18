package com.example.resilience.service;

import com.example.resilience.api.dto.OrderRequest;
import com.example.resilience.api.dto.OrderResult;
import com.example.resilience.client.inventory.InventoryResponse;
import com.example.resilience.client.payment.PaymentResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.UUID;

/**
 * Orchestrates the full order flow across three resilient services.
 *
 * Flow:
 *   1. Check inventory   (Circuit Breaker + Retry + Bulkhead)
 *   2. Process payment   (Rate Limiter + Circuit Breaker + Bulkhead + Retry)
 *   3. Reserve stock     (Circuit Breaker + Retry + Bulkhead)
 *   4. Send notification (Circuit Breaker + Bulkhead, fire-and-forget)
 *
 * Key design: each step is independently protected.
 * A notification failure does NOT roll back a successful payment.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderOrchestrationService {

    private final PaymentService paymentService;
    private final InventoryService inventoryService;
    private final NotificationService notificationService;

    public OrderResult placeOrder(OrderRequest request) {
        String orderId = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        log.info("Starting order orchestration — orderId={}", orderId);

        // Step 1: Check inventory (fallback returns optimistic response)
        InventoryResponse stock = inventoryService.checkStock(request.productId(), request.quantity());
        log.info("Inventory check — available={}, stock={}", stock.available(), stock.stockLevel());

        // Step 2: Process payment (fallback returns PENDING_RETRY status)
        PaymentResponse payment = paymentService.processPayment(
            orderId, request.amount(), request.currency()
        );
        log.info("Payment result — transactionId={}, status={}", payment.transactionId(), payment.status());

        // Step 3: Reserve stock if payment succeeded
        InventoryResponse reservation = null;
        if ("APPROVED".equals(payment.status())) {
            reservation = inventoryService.reserveStock(request.productId(), request.quantity(), orderId);
            log.info("Stock reservation — success={}", reservation.available());
        }

        // Step 4: Send notification (fire-and-forget, failure is acceptable)
        try {
            notificationService.sendOrderConfirmation(orderId, request.email());
            notificationService.sendPaymentAlert(orderId, payment.status());
        } catch (Exception e) {
            // Notification failure must never fail the order
            log.warn("Notification step failed (ignored) — orderId={}", orderId);
        }

        return new OrderResult(
            orderId,
            payment.transactionId(),
            payment.status(),
            stock.available(),
            reservation != null && reservation.available()
        );
    }
}
