# Payment Service — Event-Driven Payment Processing & Reliability (v3)

> Cloud-native payment microservice responsible for payment processing, Kafka-based saga participation, idempotent message handling, retry and Dead Letter Topic management, and reliable payment event publication.

![Java](https://img.shields.io/badge/Java-17+-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.x-brightgreen)
![Kafka](https://img.shields.io/badge/Kafka-Event--Driven-black)
![DLT](https://img.shields.io/badge/Kafka-DLT-critical)
![Architecture](https://img.shields.io/badge/Architecture-Microservices-blue)
![Tests](https://img.shields.io/badge/Tests-Repository%20%7C%20Unit%20%7C%20Slice%20%7C%20Integration-informational)
![Observability](https://img.shields.io/badge/Observability-OpenTelemetry-purple)
![Docker](https://img.shields.io/badge/Docker-Supported-2496ED)

---

## Table of Contents

- [Overview](#overview)
- [Key Features](#key-features)
- [Architecture Role](#architecture-role)
- [Communication Model](#communication-model)
- [Saga Participation](#saga-participation)
- [Idempotency Strategy](#idempotency-strategy)
- [Kafka Reliability Model](#kafka-reliability-model)
- [Dead Letter Topic (DLT)](#dead-letter-topic-dlt)
- [Tech Stack](#tech-stack)
- [Project Structure](#project-structure)
- [Domain Model](#domain-model)
- [Kafka Topics](#kafka-topics)
- [API Endpoints](#api-endpoints)
- [Kafka Publishing Design](#kafka-publishing-design)
- [Validation & Error Handling](#validation--error-handling)
- [Security](#security)
- [Configuration](#configuration)
- [Run Locally](#run-locally)
- [Run with Docker](#run-with-docker)
- [Testing Strategy](#testing-strategy)
- [Observability](#observability)
- [Version History](#version-history)
- [Roadmap](#roadmap)
- [Author](#author)

---

## Overview

The **Payment Service** is responsible for **processing and managing payments** in a distributed microservice architecture.

It supports both:

- synchronous communication for payment queries
- asynchronous Kafka communication for event-driven payment execution
- saga participation for distributed consistency
- idempotent handling of messages
- retry and dead-letter strategies for resilient processing

This service is part of the **Cloud Native Architecture v3** and is designed to be:

- scalable
- reliable
- fault-tolerant
- event-driven
- production-oriented

---

## Key Features

- Payment creation and validation
- Payment persistence and retrieval
- Participation in saga workflows
- Kafka-based asynchronous payment processing
- Kafka-based payment result publishing
- Idempotent processing to prevent duplicates
- Retry and Dead Letter Topic support
- Decoupled Kafka publishing through a dedicated `KafkaPublish` component
- Repository, unit, slice, and integration test coverage
- Dockerized execution support

---

## Architecture Role

The Payment Service acts as the **payment execution component** of the platform.

### Responsibilities

- process payment commands
- validate payment requests
- persist payment state
- publish payment result events
- participate in distributed saga flows
- guarantee idempotent consumption
- isolate failed Kafka messages through DLT handling

### Position in the system

```text
Order Service
   ↓
Kafka
   ↓
Payment Service
   ↓
Database
   ↓
Kafka (result event)
   ↓
Order Service
````

The Payment Service is a core participant in the event-driven business workflow.

---

## Communication Model

The Payment Service uses a **hybrid communication model**.

### Synchronous Communication

Used for lightweight internal queries such as:

* payment status lookup
* payment detail retrieval
* internal diagnostic or reporting access

Typical flow:

```text
Order Service / API Gateway → Payment Service → Database
```

This communication is internal and not meant for direct public use.

### Asynchronous Communication

Used for actual payment processing and saga coordination.

Typical flow:

```text
OrderCreatedEvent
   ↓
Payment Service consumes event
   ↓
Payment processed
   ├─ PaymentSucceeded event
   └─ PaymentFailed event
```

This allows:

* loose coupling
* safer distributed processing
* better resilience under partial failure

---

## Saga Participation

The Payment Service participates in a **choreography-based Saga**.

### Why Saga?

In a microservice architecture:

* one distributed transaction cannot span multiple databases safely
* consistency must be achieved without 2PC

The Payment Service therefore:

* processes its own local transaction
* publishes the outcome
* lets other services react asynchronously

### Simplified flow

```text
Order Service
   ↓  OrderCreatedEvent
Payment Service
   ├─ PaymentSucceeded → Kafka
   └─ PaymentFailed → Kafka
```

### Compensation principle

If a payment fails:

* a failure event is emitted
* the Order Service performs the compensation action

The Payment Service does **not** directly invoke rollback logic in the Order Service.

---

## Idempotency Strategy

Kafka provides **at-least-once delivery**, which means the same message may be redelivered.

Without idempotency, this can lead to:

* duplicate payment execution
* inconsistent state
* unreliable business behavior

### Idempotency goal

The Payment Service ensures **exactly-once business behavior**, even when Kafka redelivers the same event.

### Strategy

1. Receive the event
2. Check whether the payment or idempotency key already exists
3. If already processed → ignore safely
4. If not processed → execute business logic
5. Persist the idempotency marker

### Benefits

* duplicate payments are prevented
* retries are safe
* processing remains consistent across failures

---

## Kafka Reliability Model

Kafka is the backbone of payment orchestration.

### Reliability goals

* decouple Order and Payment services
* support fault-tolerant processing
* avoid message loss
* isolate poison messages
* improve recovery and diagnosis

### Event flow

```text
payment-request
   ↓
Payment consumer
   ├─ success → payment-success / payment-failed
   └─ failure → payment-request.DLT
```

The service is designed not only to process events, but also to remain operable under failure conditions.

---

## Dead Letter Topic (DLT)

The Payment Service supports **Dead Letter Topic (DLT)** handling for non-recoverable Kafka processing failures.

### Why DLT is needed

Some messages may fail permanently because of:

* invalid business data
* malformed payloads
* inconsistent state
* non-recoverable processing errors

Instead of retrying forever, these messages are redirected to a DLT.

### DLT purpose

The Dead Letter Topic provides:

* failure isolation
* safer consumer behavior
* improved operability
* debugging visibility
* replay/recovery opportunities

### Conceptual flow

```text
payment-request
   ↓
Payment consumer
   ├─ success → normal processing
   └─ failure → payment-request.DLT
```

### Operational value

DLT events can later be:

* inspected manually
* replayed after correction
* used for alerting
* analyzed in logs and dashboards

This makes the payment pipeline more robust in production systems.

---

## Tech Stack

* **Java 17+**
* **Spring Boot 3.x**
* **Spring Data JPA**
* **Spring Kafka**
* **Kafka**
* **JUnit 5**
* **Mockito**
* **MockMvc**
* **Awaitility**
* **Testcontainers**
* **spring-kafka-test**
* **spring-security-test**
* **spring-cloud-contract-wiremock**
* **jackson-databind**
* **Docker**

---

## Project Structure

```text
src
 ├── main
 │   ├── java/com/microtest
 │   │   ├── event
 │   │   └── PaymentService
 │   │       ├── config
 │   │       ├── controller
 │   │       ├── dto
 │   │       ├── entity
 │   │       ├── enums
 │   │       ├── exception
 │   │       ├── kafka 
 │   │       ├── repository
 │   │       └── service
 │   │           └── impl 
 │   └── resources
 │       ├── application.yml
 │       └── bootstrap.yaml 
 │
 └── test
     ├── java/com/microtest/PaymentService
     │   ├── controller
     │   ├── integration
     │   ├── repository
     │   ├── service
     │   └── support
     └── resources
         └── application-test.yml
```

---

## Domain Model

### Payment Entity

A payment typically contains:

* payment id
* order reference
* amount
* status
* timestamps

### Payment Status

| State     | Description                        |
| --------- | ---------------------------------- |
| `PENDING` | Payment received but not finalized |
| `SUCCESS` | Payment processed successfully     |
| `FAILED`  | Payment processing failed          |

### Idempotency Record

The service also stores an idempotency key or marker to ensure duplicate messages are not processed twice.

---

## Kafka Topics

| Topic                 | Purpose                            |
| --------------------- | ---------------------------------- |
| `payment-request`     | Payment command from Order Service |
| `payment-success`     | Payment completed successfully     |
| `payment-failed`      | Payment failed                     |
| `payment-request.DLT` | Failed or unprocessable messages   |

---

## API Endpoints

### Retrieve Payment Status

```http
GET /payments/{id}
```

Returns payment details or payment status for internal use.

### Internal Payment Query Endpoints

Depending on your implementation, synchronous HTTP endpoints can be used for:

* status retrieval
* diagnostics
* lightweight internal lookups

The primary business workflow remains asynchronous through Kafka.

---

## Kafka Publishing Design

A major improvement in this version is the introduction of the **`KafkaPublish`** component.

### Why this component?

The goal is to keep **business logic independent of Kafka internals**.

Instead of embedding `KafkaTemplate` or topic-specific logic directly inside services, event publishing is delegated to a dedicated class.

### Benefits

* cleaner service layer
* better separation of concerns
* easier testing
* easier support for multiple topics and event types
* easier future extension without modifying business services

### Design intention

```text
Controller / Listener
   ↓
Service
   ↓
KafkaPublish
   ↓
KafkaTemplate / Kafka internals
```

This keeps business services focused on payment logic rather than transport details.

---

## Validation & Error Handling

The Payment Service validates:

* business correctness of payment requests
* payment duplication through idempotency
* non-recoverable Kafka processing scenarios

### Error handling strategy

* transient failures can be retried
* non-recoverable failures are redirected to DLT
* duplicated messages are ignored safely through idempotency logic

### Reliability goals

* avoid duplicate business execution
* avoid blocking the Kafka consumer
* preserve failed messages for analysis

---

## Security

* The Payment Service is not publicly accessible
* It communicates through internal HTTP and Kafka channels
* Security is enforced at the gateway and service-network level
* Test support includes `spring-security-test`

---

## Configuration

This service is designed to retrieve configuration from a **Config Server** in cloud environments.

Typical externalized properties include:

* datasource configuration
* Kafka bootstrap servers
* topic names
* DLT topic names
* server port
* service registration settings

### Test Configuration

For tests, external dependencies such as Config Server should be disabled.

Example:

```yaml
spring:
  cloud:
    config:
      enabled: false
```

---

## Run Locally

### Prerequisites

* Java 17+
* Maven
* Running database
* Kafka broker
* Config Server running if required by your environment
* Discovery service running if required by your environment

### Start the service

```bash
mvn clean spring-boot:run
```

### Run tests

```bash
mvn test
```

---

## Run with Docker

### Build the jar

```bash
mvn clean package
```

### Build the Docker image

```bash
docker build -t payment-service:3.0 .
```

### Run the container

```bash
docker run -p 8081:8081 payment-service:3.0
```

### Example with environment variables

```bash
docker run -p 8081:8081 \
  -e SPRING_PROFILES_ACTIVE=docker \
  -e KAFKA_BOOTSTRAP_SERVERS=localhost:9092 \
  payment-service:3.0
```

If your architecture uses Config Server, Discovery, Kafka, or Database, make sure the container can reach them through the correct network configuration.

---

## Testing Strategy

This service includes several layers of tests.

### Repository Tests

Verify:

* payment persistence
* payment status transitions
* idempotency persistence
* repository query behavior

### Unit Tests

Verify:

* payment business logic
* idempotency handling
* event publishing decision flow
* service-level behavior independent of Kafka internals

### Slice Tests

Verify:

* controller mappings
* HTTP status codes
* request/response contracts
* controller-level validation

### Integration Tests

Verify:

* full Spring context behavior
* Kafka consumption and publication
* asynchronous workflow correctness
* DLT routing behavior
* dependent service stubbing when required

### Integration test dependencies

* `spring-kafka-test`
* `container-kafka-test`
* `junit-jupiter`
* `awaitility`
* `spring-cloud-contract-wiremock`

### Additional test dependencies

* `spring-security-test`
* `jackson-databind`

---

## Observability

The service is designed to integrate with a cloud-native observability stack:

* **OpenTelemetry**
* **Prometheus**
* **Loki**
* **Tempo**
* **Grafana**
* **Kafka metrics and traces**

This supports:

* payment processing tracing
* retry visibility
* DLT monitoring
* idempotency diagnostics
* saga flow analysis
* consumer health monitoring

---

## Version History

### v3

* Added `KafkaPublish` component to isolate Kafka internals from business logic
* Improved service design to support multiple topics and event types without modifying business services
* Added `spring-security-test` and `jackson-databind` for tests
* Added repository tests
* Added unit tests
* Added controller slice tests
* Added integration test dependencies
* Added integration tests

### v2

* Added Principe of Clean Code

### v1

* Initial payment service foundation
* Kafka-based payment processing
* Saga participation
* Idempotency support
* Retry and DLT handling foundation

---

## Roadmap

* Add OpenAPI / Swagger documentation
* Add CI/CD pipeline badges
* Add DLT replay/reprocessing strategy
* Add contract tests with Order Service
* Add advanced payment observability dashboards
* Add production deployment manifests

---

## Author

**Bah Youne**

Founder & Backend / Full Stack Java Developer

* GitHub: [http://github.com/bahyoune]
* LinkedIn: [http://linkedin.com/in/younoussa-bah]


---

## License

This project is shared for educational, portfolio, and demonstration purposes unless specified otherwise.


