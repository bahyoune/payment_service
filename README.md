# Payment Service

The **Payment Service** is responsible for **processing and managing payments** in a distributed microservices environment.

It supports both:

* **Synchronous communication** (HTTP) for querying payment data
* **Asynchronous communication** (Kafka) for reliable, event-driven payment processing

The service is designed with **Saga Pattern**, **Idempotency**, and **Fault Tolerance** to guarantee **consistency and correctness** in a distributed system.

---

## Responsibilities

The Payment Service handles:

* Payment creation and validation
* Payment persistence and retrieval
* Participation in **Saga workflows**
* Publishing payment events to Kafka
* Consuming payment commands from Kafka
* Idempotent processing (no duplicate payments)
* Error handling with retries and DLT

---

## Communication Patterns

### Synchronous Communication (HTTP)

The service exposes internal HTTP endpoints used by:

* API Gateway
* Other internal services (e.g. Order Service)

Typical use cases:

* Fetch payment status
* Retrieve payment details
* Perform lightweight synchronous queries

**Example**

```
Order Service -> Payment Service -> Database
```

This communication:

* Uses service discovery (Eureka)
* Is load-balanced by the API Gateway
* Is never exposed publicly

---

### Asynchronous Communication (Kafka)

All **payment processing** is handled asynchronously using **Kafka**.

* Order Service publishes a `OrderCreatedEvent` event
* Payment Service consumes the event
* Payment Service publishes a result event
* Order Service continues the Saga flow

This ensures:

* Loose coupling
* High reliability
* Resilience to partial failures

---

## Saga Pattern Integration

### Why Saga?

In a microservices architecture:

* Transactions cannot span multiple services
* Distributed consistency must be achieved without 2PC

The Payment Service participates in a **choreography-based Saga**.

---

### Saga Flow (Simplified)

```
Order Service
   │
   │  OrderCreatedEvent
   
Payment Service
   │
   ├── PaymentSucceeded -> Kafka
   │
   └── PaymentFailed -> Kafka
```

Each service:

* Executes a **local transaction**
* Publishes the outcome
* Reacts to events from other services

---

### Compensation Handling

If a payment fails:

* A failure event is published
* The Order Service compensates (e.g. cancel order)

The Payment Service **never directly calls** the Order Service to roll back.

---

## Idempotency (No Duplicate Payments)

### Problem

Kafka provides **at-least-once delivery**.
This means:

* Messages may be redelivered
* Consumers may process the same event more than once

Without idempotency, this could lead to:

* Duplicate payments
* Inconsistent state

---

### Solution

The Payment Service enforces **idempotent processing** using a unique key:

* `paymentId`
* `orderId`
* or Kafka message key

---

### Idempotency Strategy

1. Check if the payment has already been processed
2. If yes -> ignore the event
3. If no -> process and persist
4. Store the idempotency key

This guarantees:

* Exactly-once business behavior
* Safe retries
* Crash-resilient processing

---

## Retry & Dead Letter Topic (DLT)

### Retry Strategy

Transient failures (e.g. DB unavailable):

* Are retried automatically
* Use controlled backoff

### Dead Letter Topic

Non-recoverable errors (e.g. invalid amount):

* Are sent directly to a **DLT**
* Can be inspected or reprocessed manually

This prevents:

* Infinite retry loops
* Blocking the consumer

---

## Kafka Topics

| Topic                 | Purpose                            |
| --------------------- | ---------------------------------- |
| `payment-request`     | Payment command from Order Service |
| `payment-success`     | Payment completed successfully     |
| `payment-failed`      | Payment failed                     |
| `payment-request.DLT` | Failed messages                    |

---

## Database Interaction

The Payment Service:

* Persists payment records
* Tracks payment status
* Stores idempotency keys
* Supports transactional guarantees per message

Each Kafka message is processed within a **local database transaction**.

---

## Service Isolation & Security

* The Payment Service is **not publicly accessible**
* It communicates only via:

  * API Gateway (HTTP)
  * Kafka (async)
* Security is enforced at the gateway level
* Internal communication is trusted but isolated

---

## Observability

The Payment Service integrates with:

* **OpenTelemetry**
* **Prometheus** (metrics)
* **Loki** (Logs)
* **Tempo** (distributed tracing)
* **Grafana** (dashboards)
* **Kafka metrics & traces**

This enables:

* End-to-end payment tracing
* Retry & DLT visibility
* Per-instance metrics
* Saga flow analysis

---

## Startup Order

The Payment Service depends on:

1. Config Server
2. Eureka Discovery
3. Kafka Broker
4. Database

Once started, it:

* Registers with Eureka
* Subscribes to Kafka topics
* Becomes available for Saga participation

---

## Why this design?

This design:

* Prevents duplicate payments
* Supports horizontal scaling
* Survives failures gracefully
* Aligns with real-world financial systems
* Follows event-driven microservice best practices

It reflects patterns used in **production-grade payment platforms**.

---

## Summary

* Sync & async communication
* Saga-based payment processing
* Idempotent message handling
* Kafka-backed reliability
* Retry & DLT support
* Fully observable



