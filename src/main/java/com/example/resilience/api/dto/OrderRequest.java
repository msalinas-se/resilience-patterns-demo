package com.example.resilience.api.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record OrderRequest(
    @NotBlank String productId,
    @Min(1) int quantity,
    @NotNull @Positive BigDecimal amount,
    @NotBlank String currency,
    @Email @NotBlank String email
) {}
