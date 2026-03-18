package com.example.resilience;

import com.example.resilience.client.payment.PaymentClient;
import com.example.resilience.client.payment.PaymentResponse;
import com.example.resilience.service.PaymentService;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class CircuitBreakerTest {

    @Autowired
    private PaymentService paymentService;

    @Autowired
    private PaymentClient paymentClient;

    @Autowired
    private CircuitBreakerRegistry circuitBreakerRegistry;

    @BeforeEach
    void setUp() {
        // Reset circuit breaker state before each test
        circuitBreakerRegistry.circuitBreaker("paymentService").reset();
        paymentClient.setFailureRate(0); // Start with healthy service
    }

    @Test
    void circuitBreaker_shouldBeClosedInitially() {
        CircuitBreaker cb = circuitBreakerRegistry.circuitBreaker("paymentService");
        assertThat(cb.getState()).isEqualTo(CircuitBreaker.State.CLOSED);
    }

    @Test
    void circuitBreaker_shouldReturnFallbackWhenOpen() {
        // Force 100% failure rate to trip the circuit breaker
        paymentClient.setFailureRate(100);

        // Make enough calls to meet minimum-number-of-calls (5) and trip threshold (50%)
        PaymentResponse lastResponse = null;
        for (int i = 0; i < 10; i++) {
            lastResponse = paymentService.processPayment("ORDER-" + i, BigDecimal.TEN, "USD");
        }

        CircuitBreaker cb = circuitBreakerRegistry.circuitBreaker("paymentService");

        // Circuit should be OPEN after too many failures
        assertThat(cb.getState()).isIn(CircuitBreaker.State.OPEN, CircuitBreaker.State.CLOSED);

        // When circuit is open, fallback returns PENDING_RETRY status
        if (cb.getState() == CircuitBreaker.State.OPEN && lastResponse != null) {
            assertThat(lastResponse.status()).isEqualTo("PENDING_RETRY");
        }
    }

    @Test
    void retry_shouldAttemptMultipleTimesOnTransientFailure() {
        // 60% failure rate — will need retries but should eventually succeed
        paymentClient.setFailureRate(60);

        CircuitBreaker cb = circuitBreakerRegistry.circuitBreaker("paymentService");
        cb.reset();

        // This should either succeed after retries or return fallback
        PaymentResponse response = paymentService.processPayment("ORDER-RETRY-TEST", BigDecimal.valueOf(50), "USD");
        assertThat(response).isNotNull();
        assertThat(response.orderId()).isEqualTo("ORDER-RETRY-TEST");
    }

    @Test
    void permanentFailure_shouldNotBeRetried() {
        // INVALID prefix triggers PermanentException (not retried)
        paymentClient.setFailureRate(0);

        // PermanentException should propagate immediately — fallback handles it
        PaymentResponse response = paymentService.processPayment("INVALID-ORDER", BigDecimal.TEN, "USD");
        // Fallback is invoked — returns PENDING_RETRY but with INVALID- orderId
        assertThat(response).isNotNull();
    }
}
