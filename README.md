# Resilience Patterns Demo

Circuit Breaker + Retry + Bulkhead + Rate Limiter with **Resilience4j**, **Spring Boot 3**, and **Java 21**.

Simulates a microservice that orchestrates three flaky external services (payment, inventory, notifications) and demonstrates how each pattern protects the system under real failure conditions.

---

## Architecture

```
                        ┌─────────────────────────────────────────────────┐
                        │              resilience-patterns-demo            │
                        │                                                   │
  HTTP Client           │  ┌─────────────────────────────────────────┐    │
      │                 │  │        OrderOrchestrationService         │    │
      ▼                 │  └──────────┬────────────┬────────────┬─────┘    │
 OrderController        │             │            │            │           │
 SimulationController   │             ▼            ▼            ▼           │
 ResilienceMetrics      │     PaymentService  InventoryService  NotifService│
                        │         │                │                │       │
                        │    [RL+CB+BH+Retry] [CB+BH+Retry]  [CB+BH only] │
                        │         │                │                │       │
                        └─────────┼────────────────┼────────────────┼───────┘
                                  ▼                ▼                ▼
                           PaymentClient    InventoryClient  NotificationClient
                           (30% failure)    (40% failure)    (20% failure)
                           (configurable)   (configurable)   (configurable)
```

---

## The Four Patterns

### 1. Circuit Breaker
Monitors failure rate. When failures exceed the threshold, the circuit **OPENS** and all calls are immediately rejected (no network call made). After a wait period, it enters **HALF_OPEN** and probes recovery with a few test calls.

```
CLOSED ──(failure rate > 50%)──► OPEN ──(wait 10s)──► HALF_OPEN ──(success)──► CLOSED
                                                                   └──(fail)──► OPEN
```

| State | Behavior |
|-------|----------|
| CLOSED | Normal operation, monitoring failures |
| OPEN | All calls rejected immediately, fallback invoked |
| HALF_OPEN | Limited test calls allowed to probe recovery |

### 2. Retry
Automatically retries **transient** failures with exponential backoff. Skips retry for **permanent** failures (400, invalid data).

```
Call ──(fail: TransientException)──► wait 500ms ──► retry
     ──(fail again)──────────────► wait 1000ms ──► retry
     ──(fail again)──────────────► wait 2000ms ──► propagate
     ──(fail: PermanentException)──────────────────► propagate (NO retry)
```

### 3. Bulkhead
Limits **concurrent calls** to prevent one slow service from exhausting all threads.

| Service | Max Concurrent | Wait |
|---------|---------------|------|
| payment | 10 | 100ms |
| inventory | 20 | 50ms |
| notification | 5 | 0ms (fail fast) |

### 4. Rate Limiter
Controls call frequency. Payment service: max 20 calls/second. External API: max 100 calls/minute.

---

## Execution Order (Stacked Annotations)

```java
@RateLimiter(name = "paymentService")     // 1st: reject if over rate limit
@CircuitBreaker(name = "paymentService")  // 2nd: reject if circuit is OPEN
@Bulkhead(name = "paymentService")        // 3rd: reject if too many concurrent
@Retry(name = "paymentService")           // 4th: retry on transient failure
public PaymentResponse processPayment(...) { ... }
```

---

## Getting Started

### Prerequisites
- Java 21+
- Maven 3.8+

### Run locally
```bash
mvn spring-boot:run
```

### Run with metrics dashboard (Prometheus + Grafana)
```bash
cd docker && docker-compose up
```

- App: http://localhost:8080
- Prometheus: http://localhost:9090
- Grafana: http://localhost:3000 (admin/admin)

---

## API Endpoints

### Place an order (triggers all 4 patterns)
```bash
curl -X POST http://localhost:8080/api/orders \
  -H "Content-Type: application/json" \
  -d '{
    "productId": "PROD-001",
    "quantity": 2,
    "amount": 99.99,
    "currency": "USD",
    "email": "test@example.com"
  }'
```

### Trip a circuit breaker (set failure rate to 80%)
```bash
curl -X POST http://localhost:8080/simulate/payment/failure-rate \
  -H "Content-Type: application/json" \
  -d '{"rate": 80}'
```

### Recover the service
```bash
curl -X POST http://localhost:8080/simulate/payment/failure-rate \
  -H "Content-Type: application/json" \
  -d '{"rate": 0}'
```

### View circuit breaker & retry metrics
```bash
curl http://localhost:8080/resilience/status
curl http://localhost:8080/actuator/health
curl http://localhost:8080/actuator/prometheus
```

### Check current failure rates
```bash
curl http://localhost:8080/simulate/status
```

---

## Demo Scenario

**Observe a Circuit Breaker trip in real time:**

```bash
# 1. Trip the circuit breaker
curl -X POST http://localhost:8080/simulate/payment/failure-rate -H "Content-Type: application/json" -d '{"rate": 80}'

# 2. Send 10 orders quickly
for i in {1..10}; do
  curl -s -X POST http://localhost:8080/api/orders \
    -H "Content-Type: application/json" \
    -d '{"productId":"PROD-001","quantity":1,"amount":10.00,"currency":"USD","email":"x@x.com"}' | jq .paymentStatus
done

# 3. Watch circuit open — responses return "PENDING_RETRY" (fallback)
curl http://localhost:8080/resilience/status

# 4. Recover the service
curl -X POST http://localhost:8080/simulate/payment/failure-rate -H "Content-Type: application/json" -d '{"rate": 0}'

# 5. Wait 10s for HALF_OPEN → CLOSED transition, then verify
curl http://localhost:8080/actuator/health
```

---

## Project Structure

```
src/main/java/com/example/resilience/
├── ResiliencePatternsApplication.java
├── api/
│   ├── OrderController.java          # POST /api/orders
│   ├── SimulationController.java     # POST /simulate/* (control failure rates)
│   └── dto/
│       ├── OrderRequest.java
│       ├── OrderResult.java
│       └── FailureRateRequest.java
├── service/
│   ├── OrderOrchestrationService.java  # Coordinates all 3 services
│   ├── PaymentService.java             # RL + CB + Bulkhead + Retry
│   ├── InventoryService.java           # CB + Bulkhead + Retry
│   └── NotificationService.java        # CB + Bulkhead (no retry)
├── client/
│   ├── payment/PaymentClient.java      # Flaky client (configurable failure %)
│   ├── inventory/InventoryClient.java
│   └── notification/NotificationClient.java
├── exception/
│   ├── TransientException.java         # Retried
│   ├── PermanentException.java         # Not retried
│   └── GlobalExceptionHandler.java     # Maps Resilience4j exceptions to HTTP
└── metrics/
    └── ResilienceMetricsEndpoint.java  # GET /resilience/status
```

---

## Key Design Decisions

**Why does `NotificationService` have no `@Retry`?**
Notifications are fire-and-forget. Retrying a notification could send duplicate emails. A failed notification is acceptable; a failed payment is not. Each service gets the resilience configuration it deserves.

**Why are fallback methods in the same class?**
Resilience4j requires fallback methods to be in the same bean as the annotated method. The fallback receives the same parameters plus the exception — this allows context-aware degraded responses.

**Why `TransientException` vs `PermanentException`?**
Not all failures are equal. A timeout is worth retrying. An invalid card number is not — retrying a `PermanentException` wastes time and can make things worse (e.g., triggering fraud detection).

---

## Observability

Key Prometheus metrics exposed at `/actuator/prometheus`:

```
resilience4j_circuitbreaker_state{name="paymentService"}
resilience4j_circuitbreaker_failure_rate{name="paymentService"}
resilience4j_retry_calls_total{name="paymentService", kind="successful_with_retry"}
resilience4j_bulkhead_available_concurrent_calls{name="paymentService"}
resilience4j_ratelimiter_available_permissions{name="paymentService"}
```
