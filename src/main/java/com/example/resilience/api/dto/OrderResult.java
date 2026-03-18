package com.example.resilience.api.dto;

public record OrderResult(
    String orderId,
    String transactionId,
    String paymentStatus,
    boolean inventoryAvailable,
    boolean stockReserved
) {}
