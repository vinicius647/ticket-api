# Ticket API

A Spring Boot REST API for creating tickets and managing their status lifecycle, secured with Keycloak (OpenID Connect) and built on a hexagonal architecture.

## Technologies

- Java 25
- Spring Boot 4.1, Spring Security (OAuth2 Resource Server), Spring Data JPA
- PostgreSQL (prod) and H2 in memory (dev), with Flyway migrations
- Apache Kafka
- springdoc-openapi (Swagger UI)
- ArchUnit
- Docker and Docker Compose

## Architecture

The project is a Maven multi-module build with two modules:

| Module | Contents | Dependencies |
| ------ | -------- | ------------ |
| `core` | Domain model, business rules, use cases and ports | None (plain Java) |
| `app` | Spring Boot application, adapters and configuration | `core` and frameworks |

```text
core  br.com.vdb.ticket.ticketapi
├── domain
│   ├── model              Ticket, TicketStatus and other domain types
│   ├── exception          Domain exceptions
│   └── constants          Shared messages
└── application
    ├── port.in            Use cases called by inbound adapters
    ├── port.out           Interfaces implemented by outbound adapters
    └── usecase            Use case implementations

app   br.com.vdb.ticket.ticketapi
├── adapter.in
│   ├── web                REST controllers, DTOs, error handling
│   ├── messaging          Kafka consumer
│   └── scheduler          Ticket timeout job
├── adapter.out
│   ├── persistence        JPA entity, repository and port implementation
│   └── keycloak           Token provider
└── config                 Bean wiring, transactions, security, scheduling, OpenAPI
```

Dependencies point inward: adapters use ports, and `core` knows nothing about adapters or frameworks. Since `core` has no Spring dependency, `config` creates its services as beans and wraps them in transactions.

`HexagonalArchitectureTest` enforces these rules with ArchUnit and runs as part of the build.

## Profiles

| | `dev` (default) | `prod` |
| - | --------------- | ------ |
| Database | H2 in memory, data is lost on restart | PostgreSQL |
| Kafka consumer | Disabled | Enabled |

The `prod` profile requires these environment variables, which Docker Compose sets for you:

| Variable | Description |
| -------- | ----------- |
| `DB_URL` | PostgreSQL JDBC URL |
| `DB_USERNAME` | Database user |
| `DB_PASSWORD` | Database password |
| `KAFKA_BOOTSTRAP_SERVERS` | Kafka broker addresses |

Both profiles issue and validate tokens through the Keycloak realm set in `KEYCLOAK_ISSUER_URI`, for example `https://keycloak.example.com/realms/code-challenge`. The token endpoint is derived from it. The token's `iss` claim must match this value exactly.

| Run mode | Default when the variable is not set |
| -------- | ------------------------------------- |
| Dev mode | `http://localhost:8080/realms/code-challenge` |
| Docker Compose | `http://host.docker.internal:8080/realms/code-challenge` |

The API starts without Keycloak, but `POST /auth/token` and protected endpoints only work once the realm is reachable.

## Running

### Dev mode

Requires JDK 25, with `JAVA_HOME` pointing to it. Use `mvnw.cmd` instead of `./mvnw` in PowerShell or cmd.

```bash
./mvnw clean install -DskipTests
```

```bash
./mvnw -pl app spring-boot:run
```

### Full stack with Docker Compose

Requires Docker. This builds both modules and starts the app in the `prod` profile with PostgreSQL and Kafka:

```bash
docker compose up -d --build
```

| Service | Port | Notes |
| ------- | ---- | ----- |
| `app` | 8181 | The API |
| `postgres` | 5435 | Database |
| `kafka` | 9092 | Broker, for clients on the host |
| `core` | None | Builds the `core` library, then exits with code 0 |

`core` is a library with no server, so its container exits as soon as it starts. Its image is the base for building `app`, which is why `app/Dockerfile` can only be built through Compose.

## API documentation

With the app running:

- Swagger UI: <http://localhost:8181/ticket-api/swagger-ui.html>
- OpenAPI document: <http://localhost:8181/ticket-api/v3/api-docs>

These pages are public and don't need a token.

To call protected endpoints from Swagger UI, get a token from `POST /auth/token`, select **Authorize**, and paste the `access_token`.

Date-times use the format `yyyy-MM-dd'T'HH:mm:ss`.

## Ticket status lifecycle

- `OPEN` can move to `IN_PROGRESS` or `CANCELLED`.
- `IN_PROGRESS` can move to `TIME_OUT`, `CANCELLED` or `CLOSED`.
- Tickets in `TIME_OUT`, `CANCELLED` or `CLOSED` can't be changed.

A scheduled job also moves `OPEN` tickets older than `ticket.open-ticket-timeout-hours` to `TIME_OUT`.

## Kafka

With the `prod` profile, the app consumes `in-progress-topic` and moves the given ticket to `IN_PROGRESS`. The message format is:

```json
{"ticketId": 1}
```

Messages that can't be applied, such as invalid JSON or an unknown ticket, are logged and skipped.

In dev mode, where there is no broker, `PUT /tickets/simulate-kafka-consumer` runs the same transition.

## Tests

```bash
./mvnw test
```

The tests run in the `dev` profile, so they need neither Docker nor PostgreSQL.
