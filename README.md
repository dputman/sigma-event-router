# sigma-event-router

Event ingestion + routing service from the Sigma-X platform. Events are submitted
over HTTP, buffered on Kafka, routed to downstream webhooks over Apache HttpClient, and tracked in
Redis. Undeliverable events are dead-lettered.

> **Runtime target:** built as a **WAR** and deployed to an external **Tomcat 9** (Servlet 4.0 /
> `javax.servlet`) on **JDK 11**. That container pins the stack to the last `javax`-namespace,
> Java-11-capable Spring generation (Spring Boot 2.7). See the [Docker](#docker) section.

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

## Stack

| Concern      | Library                                                        |
|--------------|----------------------------------------------------------------|
| Server / HTTP in | Spring Boot 2.7.18 / Spring 5.3.x, WAR on external Tomcat 9 |
| Queue        | Kafka clients 3.x + spring-kafka 2.8.x                         |
| Persistence  | Redis via Lettuce + spring-data-redis 2.7.x (ephemeral)       |
| Persistence  | MySQL via Spring Data JPA / Hibernate + HikariCP, `mysql:mysql-connector-java` (durable journal) |
| HTTP out     | Apache HttpClient 4.5.5 / HttpCore 4.4.16                      |
| Serialization| Jackson 2.13.x                                                 |
| Observability| Micrometer + Prometheus (Actuator)                            |
| Runtime      | Java 11 (records / `Stream.toList()` avoided — Java 16+ only)  |

## Build & test

```bash
mvn clean package        # compiles, runs unit tests, builds target/sigma-event-router.war
```

The unit tests (`EventRoutingServiceTest`) mock all I/O, so no broker/Redis is needed to build.
Build on JDK 11 (the runtime target); newer JDKs are not supported by this Spring generation.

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

## Docker

The [`Dockerfile`](Dockerfile) is a two-stage build: it compiles/tests/packages the WAR on a JDK 11
Maven image, then drops it into `tomcat:9.0.86-jdk11-corretto-al2` as `ROOT.war` (so the app serves
at `/`). Spring Boot 2.7's `SpringBootServletInitializer` bootstraps the app under the external
Tomcat 9 container.

```bash
docker build -t sigma-event-router:latest .

docker run --rm -p 8080:8080 \
  -e KAFKA_BOOTSTRAP_SERVERS=host.docker.internal:9092 \
  -e REDIS_HOST=host.docker.internal \
  -e MYSQL_URL=jdbc:mysql://host.docker.internal:3306/sigma_events \
  -e MYSQL_USER=sigma -e MYSQL_PASSWORD=sigma \
  sigma-event-router:latest
```

Backing services (Kafka, Redis, MySQL) must be reachable from the container; without them the Spring
context fails to start on a datasource/broker connection. See the env vars below for all overrides.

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
