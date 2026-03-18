package com.example.resilience.client.payment;

import java.math.BigDecimal;

public record PaymentResponse(
    String transactionId,
    String orderId,
    BigDecimal amount,
    String currency,
    String status
) {}
