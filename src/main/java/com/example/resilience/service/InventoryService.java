package com.example.resilience.service;

import com.example.resilience.client.inventory.InventoryClient;
import com.example.resilience.client.inventory.InventoryResponse;
import io.github.resilience4j.bulkhead.annotation.Bulkhead;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Inventory service with independent Circuit Breaker + Retry + Bulkhead.
 *
 * Key concept: each service has its OWN circuit breaker instance.
 * Inventory failing does NOT trip the Payment circuit breaker.
 * This is the Bulkhead pattern at the service-isolation level.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class InventoryService {

    private final InventoryClient inventoryClient;

    @CircuitBreaker(name = "inventoryService", fallbackMethod = "checkStockFallback")
    @Bulkhead(name = "inventoryService")
    @Retry(name = "inventoryService")
    public InventoryResponse checkStock(String productId, int quantity) {
        return inventoryClient.checkStock(productId, quantity);
    }

    @CircuitBreaker(name = "inventoryService", fallbackMethod = "reserveStockFallback")
    @Bulkhead(name = "inventoryService")
    @Retry(name = "inventoryService")
    public InventoryResponse reserveStock(String productId, int quantity, String orderId) {
        return inventoryClient.reserveStock(productId, quantity, orderId);
    }

    @SuppressWarnings("unused")
    private InventoryResponse checkStockFallback(String productId, int quantity, Exception ex) {
        log.warn("Inventory check fallback — productId={}, assuming available", productId);
        // Optimistic fallback: assume stock is available, verify async
        return new InventoryResponse(productId, true, -1, "UNKNOWN");
    }

    @SuppressWarnings("unused")
    private InventoryResponse reserveStockFallback(String productId, int quantity, String orderId, Exception ex) {
        log.warn("Inventory reserve fallback — productId={}, orderId={}", productId, orderId);
        return new InventoryResponse(productId, false, 0, "UNAVAILABLE");
    }
}
