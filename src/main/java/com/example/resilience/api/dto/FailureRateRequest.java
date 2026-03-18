package com.example.resilience.api.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public record FailureRateRequest(
    @Min(0) @Max(100) int rate
) {}
