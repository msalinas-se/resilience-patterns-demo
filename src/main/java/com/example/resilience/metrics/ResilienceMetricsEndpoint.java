package com.example.resilience.metrics;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.retry.RetryRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Human-readable summary of all Resilience4j pattern states.
 * Use this alongside /actuator/prometheus for Grafana dashboards.
 *
 * GET /resilience/status
 */
@RestController
@RequestMapping("/resilience")
@RequiredArgsConstructor
public class ResilienceMetricsEndpoint {

    private final CircuitBreakerRegistry circuitBreakerRegistry;
    private final RetryRegistry retryRegistry;

    @GetMapping("/status")
    public Map<String, Object> getResilienceStatus() {
        Map<String, Object> status = new LinkedHashMap<>();

        Map<String, Object> circuitBreakers = new LinkedHashMap<>();
        circuitBreakerRegistry.getAllCircuitBreakers().forEach(cb -> {
            CircuitBreaker.Metrics metrics = cb.getMetrics();
            Map<String, Object> cbInfo = new LinkedHashMap<>();
            cbInfo.put("state", cb.getState().name());
            cbInfo.put("failureRate", metrics.getFailureRate() + "%");
            cbInfo.put("slowCallRate", metrics.getSlowCallRate() + "%");
            cbInfo.put("bufferedCalls", metrics.getNumberOfBufferedCalls());
            cbInfo.put("failedCalls", metrics.getNumberOfFailedCalls());
            cbInfo.put("successfulCalls", metrics.getNumberOfSuccessfulCalls());
            cbInfo.put("notPermittedCalls", metrics.getNumberOfNotPermittedCalls());
            circuitBreakers.put(cb.getName(), cbInfo);
        });
        status.put("circuitBreakers", circuitBreakers);

        Map<String, Object> retries = new LinkedHashMap<>();
        retryRegistry.getAllRetries().forEach(retry -> {
            Map<String, Object> retryInfo = new LinkedHashMap<>();
            retryInfo.put("successfulCallsWithoutRetry", retry.getMetrics().getNumberOfSuccessfulCallsWithoutRetryAttempt());
            retryInfo.put("successfulCallsWithRetry", retry.getMetrics().getNumberOfSuccessfulCallsWithRetryAttempt());
            retryInfo.put("failedCallsWithoutRetry", retry.getMetrics().getNumberOfFailedCallsWithoutRetryAttempt());
            retryInfo.put("failedCallsWithRetry", retry.getMetrics().getNumberOfFailedCallsWithRetryAttempt());
            retries.put(retry.getName(), retryInfo);
        });
        status.put("retries", retries);

        return status;
    }
}
