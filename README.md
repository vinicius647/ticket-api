# Ticket API

A Spring Boot REST API for support tickets: it registers tickets, moves them through their status lifecycle with a prioritized processing queue, times out stale tickets and reports counts per status. It is secured with Keycloak (OpenID Connect) and built on a hexagonal architecture.

## Technologies

- Java 25
- Spring Boot 4.1, Spring Security (OAuth2 Resource Server), Spring Data JPA
- PostgreSQL (prod) and H2 in memory (dev), with Flyway migrations
- ShedLock for the scheduled timeout job
- Resilience4j for retry, rate limiting and bulkhead
- springdoc-openapi (Swagger UI)
- JUnit 5, Mockito, Testcontainers and ArchUnit
- JaCoCo for test coverage, with a 90% minimum
- Docker and Docker Compose

## Features

| Requirement | Endpoint |
| ----------- | -------- |
| Register a ticket. The owner's email comes from the token | `POST /tickets` |
| Change a ticket's status | `PUT /tickets/change-status` |
| Move the next tickets from `OPEN` to `IN_PROGRESS` through the processing queue | `POST /tickets/queue/next` |
| View the processing queue | `GET /tickets/queue` |
| List tickets, with optional filters by status, owner email and creation period | `GET /tickets` |
| Count tickets in each status | `GET /tickets/summary` |
| Get or update a ticket | `GET /tickets/{id}`, `PUT /tickets` |
| Get a token from Keycloak | `POST /auth/token` |

`OPEN` tickets older than 24 hours are moved to `TIMED_OUT` by a scheduled job.

## Ticket status lifecycle

| From | To | How |
| ---- | -- | --- |
| `OPEN` | `IN_PROGRESS` | Only through the processing queue |
| `OPEN` | `CANCELED` | `PUT /tickets/change-status` |
| `OPEN` | `TIMED_OUT` | Only through the timeout job, after 24 hours |
| `IN_PROGRESS` | `CLOSED`, `TIMED_OUT`, `CANCELED` | `PUT /tickets/change-status` |

`CLOSED`, `CANCELED` and `TIMED_OUT` are final: the completion date is set and the ticket can't change anymore. Any other transition returns `400`.

### Processing queue

The queue holds every `OPEN` ticket, ordered by highest priority first and then by oldest creation date. `POST /tickets/queue/next?limit=n` takes up to `n` tickets (1 by default, at most 100) from the head of the queue, moves them to `IN_PROGRESS` and returns them. It returns `204` when the queue is empty.

The queue is a PostgreSQL query using `SELECT ... FOR UPDATE SKIP LOCKED`, backed by an index in queue order. Each worker locks the tickets it takes, and concurrent workers skip those rows instead of waiting, so any number of workers or API instances can pull from the queue without taking the same ticket twice.

## Consistency and scale

The application is stateless, so it scales by running more instances behind a load balancer. The rules that keep state transitions correct under concurrency are:

- **Optimistic locking:** every ticket has a version. A change based on an outdated copy fails with `409 Conflict` instead of overwriting the newer state, and the client can reload and retry.
- **Row locks in the queue:** see [Processing queue](#processing-queue).
- **Timeout job:** ShedLock ensures that only one instance runs it at a time. It updates tickets in batches of `ticket.timeout-batch-size`, each in its own transaction, so it never holds millions of row locks at once. It increments each ticket's version and only changes tickets that are still `OPEN`, so it can't overwrite a concurrent change, and a request holding an older copy can't undo the timeout.
- **Indexes** cover the queue order, the timeout query and the listing filters (see the Flyway migrations).
- **Pagination:** lists are paginated, with at most 100 items per page.

### Resilience

Resilience4j protects the API and its calls to Keycloak. Its settings are under `resilience4j` in `application.yml`.

| Where | Pattern | Default | When it triggers |
| ----- | ------- | ------- | ---------------- |
| Keycloak token request (`POST /auth/token`) | Retry `keycloak` | 3 attempts, waiting 500ms and then 1s | 5xx responses, connection errors and timeouts (2s to connect, 5s to read). A 4xx response, such as invalid credentials, fails at once |
| Every `/tickets` endpoint | Rate limiter `tickets` | 100 requests per second | Excess requests get `429 Too Many Requests` at once |
| Every `/tickets` endpoint | Bulkhead `tickets` | 50 concurrent requests | Excess requests get `503 Service Unavailable` at once |
| `POST /auth/token` | Rate limiter `auth` | 5 requests per second | Excess requests get `429` at once, which slows down repeated password guessing |
| `POST /auth/token` | Bulkhead `auth` | 5 concurrent requests | Excess requests get `503` at once, so logins waiting on Keycloak can't tie up the server |

The `429` and `503` responses carry a `Retry-After: 1` header. Each limit is shared by all users of its endpoints, and each application instance has its own, so the total capacity grows with the number of instances.

These limits are global, not per user or IP address: they cap the guessing rate, but an attacker who hits the `auth` limit also delays other users' logins. To lock out an account after repeated wrong passwords, also enable **Brute Force Detection** in the Keycloak realm settings (**Realm settings → Security defenses**).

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
│   └── scheduler          Ticket timeout job
├── adapter.out
│   ├── persistence        JPA entity, repository and port implementation
│   └── keycloak           Token provider
└── config                 Bean wiring, transactions, security, scheduling, OpenAPI
```

Dependencies point inward: adapters use ports, and `core` knows nothing about adapters or frameworks. Since `core` has no Spring dependency, `config` creates its services as beans and wraps them in transactions.

`HexagonalArchitectureTest` enforces these rules with ArchUnit and runs as part of the build.

## Configuration

| | `dev` (default) | `prod` |
| - | --------------- | ------ |
| Database | H2 in memory, data is lost on restart | PostgreSQL |

The `prod` profile requires these environment variables, which Docker Compose sets for you:

| Variable | Description |
| -------- | ----------- |
| `DB_URL` | PostgreSQL JDBC URL |
| `DB_USERNAME` | Database user |
| `DB_PASSWORD` | Database password |

These variables are optional in both profiles:

| Variable | Default | Description |
| -------- | ------- | ----------- |
| `KEYCLOAK_ISSUER_URI` | `https://web.vdbsoftware.com.br/realms/testrealm` | Keycloak realm that issues and validates tokens |
| `KEYCLOAK_EMAIL_CLAIM` | `userEmail` | Token claim holding the user's email. The standard `email` claim is used when it is missing |
| `TICKET_TIME_ZONE` | `America/Sao_Paulo` | Time zone of every stored and returned date |

The token endpoint is derived from `KEYCLOAK_ISSUER_URI`, and the token's `iss` claim must match it exactly. The API starts without Keycloak, but `POST /auth/token` and protected endpoints only work once the realm is reachable.

### Keycloak client

`POST /auth/token` uses the password grant with the client `ticket-client`. In Keycloak, that client needs:

- **Client authentication** off, since the API sends no client secret.
- **Direct access grants** on.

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

Requires Docker. This builds both modules and starts the app in the `prod` profile with PostgreSQL:

```bash
docker compose up -d --build
```

| Service | Port | Notes |
| ------- | ---- | ----- |
| `app` | 8181 | The API |
| `postgres` | 5435 | Database |
| `core` | None | Builds the `core` library, then exits with code 0 |

`core` is a library with no server, so its container exits as soon as it starts. Its image is the base for building `app`, which is why `app/Dockerfile` can only be built through Compose.

## Using the API

With the app running:

- Swagger UI: <http://localhost:8181/ticket-api/swagger-ui.html>
- OpenAPI document: <http://localhost:8181/ticket-api/v3/api-docs>

These pages are public and don't need a token. Every other endpoint, except `POST /auth/token`, requires a bearer token.

```bash
curl -X POST http://localhost:8181/ticket-api/auth/token -H "Content-Type: application/json" -d '{"username":"your-user","password":"your-password"}'
```

In Swagger UI, select **Authorize** and paste the `access_token` from the response.

Date-times use the format `yyyy-MM-dd'T'HH:mm:ss`.

## Tests

```bash
./mvnw clean verify
```

| Tests | What they cover | Needs |
| ----- | --------------- | ----- |
| `core` unit tests | Status transitions, domain rules and use cases | Nothing |
| `TicketControllerTest` | Endpoints, validation, security and error responses | Nothing |
| `TicketApiApplicationTests` | Application startup and the queue on H2 | Nothing |
| `KeycloakTokenAdapterTest` | Retry of the token request against a mocked Keycloak | Nothing |
| `TicketControllerRateLimiterTest`, `TicketControllerBulkheadTest`, `AuthenticationControllerResilienceTest` | `429` and `503` responses from the rate limiters and the bulkheads | Nothing |
| `HexagonalArchitectureTest` | Architecture rules | Nothing |
| `TicketPostgresIT` | Queue order, concurrent workers, optimistic locking, timeout batches, filters and summary on a real PostgreSQL | Docker |

`./mvnw test` runs everything except `TicketPostgresIT`, so it doesn't need Docker. `verify` also runs `TicketPostgresIT`, which starts PostgreSQL with Testcontainers.

### Coverage

JaCoCo measures the coverage of each module, counting both the unit and the integration tests. `verify` fails if a module's line or branch coverage is below 90%. The reports are in `core/target/site/jacoco/index.html` and `app/target/site/jacoco/index.html`, and CI uploads them as the `coverage-reports` artifact.

Code generated by MapStruct, code generated by Lombok and `TicketApiApplication` are left out of the coverage. The minimum is the `jacoco.minimum` property in the root `pom.xml`. To build the reports without enforcing it:

```bash
./mvnw verify -Djacoco.haltOnFailure=false
```
