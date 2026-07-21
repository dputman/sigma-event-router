# sigma-event-router

Next-generation event ingestion + routing service from the Sigma-X platform. Events are submitted
over HTTP, buffered on Kafka, routed to downstream webhooks over Apache HttpClient, and tracked in
Redis. Undeliverable events are dead-lettered.

```
HTTP POST ──▶ EventController ──▶ Kafka (events.inbound) ──▶ EventConsumer
                    │                                              │
                    ▼                                              ▼
              Redis (status/idempotency)  ◀── EventRoutingService ──▶ Apache HttpClient ──▶ downstream
                                                   │   │
                              (terminal outcome)   │   ▼ (on exhaustion)
                                                   │  Kafka (events.deadletter)
                                                   ▼
                                        MySQL (durable event journal)
```

Two persistence tiers with different lifetimes: **Redis** holds ephemeral, TTL'd delivery status and
idempotency claims; **MySQL** holds a durable journal of terminal outcomes (delivered / no-route /
dead-lettered) that outlives the Redis TTL and is queryable.

## Stack (next-gen generation from the dependency audit)

| Concern      | Library                                                        |
|--------------|----------------------------------------------------------------|
| Server / HTTP in | Spring Boot 4.0.2 / Spring 7.0.3, embedded Tomcat 11       |
| Queue        | Kafka clients 4.1.1 + spring-kafka 4.0.2                       |
| Persistence  | Redis via Lettuce 6.8.2 + spring-data-redis 4.0.2 (ephemeral) |
| Persistence  | MySQL via Spring Data JPA / Hibernate + HikariCP, `com.mysql:mysql-connector-j` (durable journal) |
| HTTP out     | Apache HttpClient 4.5.5 / HttpCore 4.4.16                      |
| Serialization| Jackson 2.20.x                                                 |
| Observability| Micrometer + Prometheus (Actuator)                            |
| Runtime      | Java 17+                                                        |

## Build & test

```bash
mvn clean package        # compiles, runs unit tests, builds the executable jar
```

The unit tests (`EventRoutingServiceTest`) mock all I/O, so no broker/Redis is needed to build.

## Run

Requires a Kafka broker and Redis reachable. Quick local infra:

```bash
docker run -d --name redis -p 6379:6379 redis:7
docker run -d --name kafka -p 9092:9092 apache/kafka:4.1.1
docker run -d --name mysql -p 3306:3306 \
  -e MYSQL_DATABASE=sigma_events -e MYSQL_USER=sigma \
  -e MYSQL_PASSWORD=sigma -e MYSQL_ROOT_PASSWORD=root mysql:8.4

mvn spring-boot:run
```

The `event_journal` table is created automatically on startup (`spring.jpa.hibernate.ddl-auto=update`;
override with `JPA_DDL_AUTO`).

Override endpoints with env vars: `KAFKA_BOOTSTRAP_SERVERS`, `REDIS_HOST`, `REDIS_PORT`,
`MYSQL_URL`, `MYSQL_USER`, `MYSQL_PASSWORD`, `ROUTE_ORDERS_URL`, `ROUTE_USERS_URL`.

## API

Submit an event (returns `202 Accepted`):

```bash
curl -X POST http://localhost:8080/api/v1/events \
  -H 'Content-Type: application/json' \
  -d '{
        "type": "order.created",
        "source": "checkout-svc",
        "idempotencyKey": "order-9931",
        "payload": { "orderId": 9931, "total": 42.50 }
      }'
```

Check ephemeral delivery status (Redis):

```bash
curl http://localhost:8080/api/v1/events/{id}
```

Query the durable journal (MySQL) — paged, filterable by `type` or `status`:

```bash
curl "http://localhost:8080/api/v1/journal?status=DELIVERED&page=0&size=20"
curl "http://localhost:8080/api/v1/journal?type=order.created"
curl "http://localhost:8080/api/v1/journal/{id}"
```

List the active routing table:

```bash
curl http://localhost:8080/api/v1/routes
```

Operational endpoints: `GET /actuator/health`, `GET /actuator/prometheus`
(counter `router_events_total{result="delivered|failed|no_route|dead_lettered"}`).

## Routing

Routes are configured under `router.routes` in `application.yml` as `type -> url` pairs. An event
whose `type` has no route is marked `NO_ROUTE`. A route that keeps failing is retried up to
`router.downstream.max-attempts` times, then published to `events.deadletter` and marked
`DEAD_LETTERED`. All state carries a `router.status-ttl` expiry in Redis.
