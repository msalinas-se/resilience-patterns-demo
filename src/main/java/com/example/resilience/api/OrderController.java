package com.example.resilience.api;

import com.example.resilience.api.dto.OrderRequest;
import com.example.resilience.api.dto.OrderResult;
import com.example.resilience.service.OrderOrchestrationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderOrchestrationService orchestrationService;

    /**
     * Place an order — triggers all 4 resilience patterns across 3 services.
     *
     * Try with:
     *   curl -X POST http://localhost:8080/api/orders \
     *     -H "Content-Type: application/json" \
     *     -d '{"productId":"PROD-001","quantity":2,"amount":99.99,"currency":"USD","email":"test@example.com"}'
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResult placeOrder(@Valid @RequestBody OrderRequest request) {
        return orchestrationService.placeOrder(request);
    }
}
