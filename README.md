# Order Pipeline

An event-driven order fulfillment pipeline demonstrating patterns for reliable
Kafka consumers in production: **idempotent processing**, **dead-letter
queues with exponential backoff retry**, and **metrics-driven observability**.

Two independently deployable Spring Boot services communicate only through
Kafka, each owning its own PostgreSQL database.

```mermaid
flowchart LR
    Client(["Client / load-generator"]) -->|"POST /orders"| OrderService["order-service"]
    OrderService -->|persist| OrderDB[(orderpipeline DB)]
    OrderService -->|"publish OrderPlacedEvent"| Topic1(["orders.placed"])

    Topic1 --> FulfillmentService["fulfillment-service"]
    FulfillmentService -->|"idempotency check + persist"| FulfillmentDB[(fulfillmentdb)]
    FulfillmentService -->|"publish OrderFulfilledEvent"| Topic2(["orders.fulfilled"])
    FulfillmentService -->|"retries exhausted"| DLT(["orders.placed-dlt"])

    OrderService -.->|/actuator/prometheus| Prometheus[(Prometheus)]
    FulfillmentService -.->|/actuator/prometheus| Prometheus
    Prometheus --> Grafana["Grafana dashboard"]
```

## Why these patterns

- **Idempotent consumers.** Kafka guarantees at-least-once delivery, so a
  crash between processing a message and committing its offset can redeliver
  it. `fulfillment-service` keeps a `processed_events` ledger keyed by event
  ID and skips anything already recorded there, so a redelivered message
  never double-fulfills an order.
- **Retry with backoff, then dead-letter.** Transient failures (simulated
  here at a configurable rate, standing in for a flaky downstream dependency)
  are retried with exponential backoff (`500ms → 1s → 2s → ...`, capped at
  `5s`, `15s` total). Once retries are exhausted, the message is published to
  `orders.placed-dlt` instead of blocking the partition indefinitely.
- **Service-owned data.** Each service has its own database and only learns
  about the other's state via Kafka events — no shared tables, no
  cross-service joins.
- **Business metrics, not just infra metrics.** Both services expose
  Micrometer/Prometheus counters for orders placed, fulfillment outcomes
  (succeeded / deduplicated / transient failure), and DLQ volume, visualized
  in a provisioned Grafana dashboard.

## Stack

Java 21 · Spring Boot 4 · Spring Kafka · Spring Data JPA · Flyway ·
PostgreSQL · Apache Kafka (KRaft) · Micrometer · Prometheus · Grafana ·
Gradle (multi-module) · Docker Compose

## Running it

Requires Docker Desktop.

```bash
docker compose up --build
```

This starts Postgres, Kafka, Prometheus, Grafana, and both services. First
build takes a few minutes (compiles both services inside the Gradle Docker
image); subsequent runs are fast.

| Service | URL |
|---|---|
| order-service | http://localhost:8081 |
| fulfillment-service | http://localhost:8082 |
| Grafana dashboard | http://localhost:3000 (anonymous viewer access; admin/admin to edit) |
| Prometheus | http://localhost:9090 |
| Kafka (host access) | localhost:9092 |

### Place an order

```bash
curl -X POST http://localhost:8081/orders \
  -H "Content-Type: application/json" \
  -d '{"customerId":"customer-1","sku":"SKU-SHOES-001","quantity":1,"amountCents":8999}'
```

```bash
curl http://localhost:8081/orders/<id>
```

### Generate load and watch it work

```bash
python scripts/load-generator.py --rate 3 --duration 60
```

Open the Grafana dashboard while it runs — with the default 30% simulated
failure rate you'll see all three fulfillment outcomes (succeeded, retried
transient failures, and occasional dead-lettered messages) show up live.

Tune the failure rate via the `FULFILLMENT_FAILURE_RATE` env var on
`fulfillment-service` in `docker-compose.yml` (0.0–1.0).

## Local development

Each module builds with the Gradle wrapper (no local Gradle install needed):

```bash
./gradlew build
```

Running a service outside Docker requires local Postgres and Kafka; the
simplest path is `docker compose up postgres kafka` and then run the service
from your IDE with `DB_HOST=localhost` and `KAFKA_BOOTSTRAP_SERVERS=localhost:9092`.

## Project layout

```
common/               shared event contracts (OrderPlacedEvent, OrderFulfilledEvent) and topic names
order-service/        REST API, places orders, publishes OrderPlacedEvent
fulfillment-service/  consumes OrderPlacedEvent, idempotent processing, DLQ + retry
observability/        Prometheus scrape config, Grafana datasource/dashboard provisioning
docker/postgres-init/ creates the second per-service database on container startup
scripts/              load-generator.py for demoing the pipeline
```

## Possible extensions

- Transactional outbox instead of dual-writing to Postgres and Kafka from
  `order-service`
- A Kafka lag exporter for per-partition consumer lag in Grafana
- Contract tests between the two services around the event schemas
