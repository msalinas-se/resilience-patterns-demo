package com.example.resilience.api;

import com.example.resilience.api.dto.FailureRateRequest;
import com.example.resilience.client.inventory.InventoryClient;
import com.example.resilience.client.notification.NotificationClient;
import com.example.resilience.client.payment.PaymentClient;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Control panel for simulating failures at runtime.
 * Use these endpoints to observe how Circuit Breakers, Retries, and Bulkheads react.
 *
 * Demo scenario:
 *  1. POST /simulate/payment/failure-rate {"rate": 80}   → trip payment circuit breaker
 *  2. Watch circuit open after 5+ calls (50% threshold)
 *  3. POST /simulate/payment/failure-rate {"rate": 0}    → service recovers
 *  4. Wait 10s → circuit moves to HALF_OPEN, then CLOSED
 *  5. Check GET /actuator/health to see circuit breaker states
 */
@RestController
@RequestMapping("/simulate")
@RequiredArgsConstructor
public class SimulationController {

    private final PaymentClient paymentClient;
    private final InventoryClient inventoryClient;
    private final NotificationClient notificationClient;

    @PostMapping("/payment/failure-rate")
    public Map<String, Object> setPaymentFailureRate(@Valid @RequestBody FailureRateRequest request) {
        paymentClient.setFailureRate(request.rate());
        return Map.of(
            "service", "payment",
            "failureRate", request.rate(),
            "message", "Failure rate updated. Send orders to observe circuit breaker behavior."
        );
    }

    @PostMapping("/inventory/failure-rate")
    public Map<String, Object> setInventoryFailureRate(@Valid @RequestBody FailureRateRequest request) {
        inventoryClient.setFailureRate(request.rate());
        return Map.of(
            "service", "inventory",
            "failureRate", request.rate()
        );
    }

    @PostMapping("/notification/failure-rate")
    public Map<String, Object> setNotificationFailureRate(@Valid @RequestBody FailureRateRequest request) {
        notificationClient.setFailureRate(request.rate());
        return Map.of(
            "service", "notification",
            "failureRate", request.rate()
        );
    }

    @GetMapping("/status")
    public Map<String, Object> getStatus() {
        return Map.of(
            "paymentFailureRate", paymentClient.getFailureRate() + "%",
            "inventoryFailureRate", inventoryClient.getFailureRate() + "%",
            "notificationFailureRate", notificationClient.getFailureRate() + "%",
            "hint", "Check /actuator/health for circuit breaker states"
        );
    }
}
