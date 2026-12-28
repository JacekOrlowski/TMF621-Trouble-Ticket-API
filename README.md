# TMF621 Trouble Ticket API

[Wersja polska](README.pl.md)

[![CI](https://github.com/JacekOrlowski/TMF621-Trouble-Ticket-API/actions/workflows/ci.yml/badge.svg?branch=main&event=push)](https://github.com/JacekOrlowski/TMF621-Trouble-Ticket-API/actions/workflows/ci.yml)
![Java 21](https://img.shields.io/badge/Java-21-orange)
![Spring Boot 3.5.8](https://img.shields.io/badge/Spring%20Boot-3.5.8-brightgreen)
![PostgreSQL 16](https://img.shields.io/badge/PostgreSQL-16-blue)
[![License: Apache 2.0](https://img.shields.io/badge/License-Apache%202.0-blue)](LICENSE)

A tenant-scoped trouble ticket service built with Java 21, Spring Boot 3.5,
PostgreSQL 16 and OAuth2 client credentials.

## Simplified API contract based on TMF621 v5.0.1

An unchanged copy of the official
[TMF621 v5.0.1 specification](microservices/trouble-ticket-api/trouble-ticket-adapters/src/main/resources/openapi/TMF621-Trouble_Ticket-v5.0.1.oas.yaml)
is kept in the repository as a reference. For **project version 1.0.0**, a simplified
API contract was created from that specification and saved in
[`trouble-ticket.yaml`](microservices/trouble-ticket-api/trouble-ticket-adapters/src/main/resources/static/openapi/trouble-ticket.yaml).
The data models were adapted to the five operations the service supports.
`PATCH` was limited to closing tickets, and a dedicated endpoint was added
for notes (`POST /troubleTicket/{id}/note`).

The first version of the simplified contract was numbered **1.0.0** (`info.version`).
**5.0.1** identifies the TM Forum specification, and **2.0.0** identifies the
project release. The v2.0.0 architecture changes preserved the API contract from v1.0.0.

OpenAPI Generator reads `trouble-ticket.yaml` to generate the Java REST interface
and data models. Swagger UI reads the same file to display the available operations.

## Try it locally

Run `docker compose up --build` from the repository root. Docker publishes
PostgreSQL on port 5432, the authorization server on 9000 and the API on 8080
on the loopback interface.

**The `.env` file is optional.** The project runs locally with the defaults in
`compose.yaml`. Docker Compose automatically reads `.env` from the repository root
when you run the command there. To override the defaults, edit `.env` or copy
`.env.example` to `.env` if the file does not exist. Use the demo credentials
only for local testing.

1. Request an access token using the demo client.

   ```sh
   curl -sS -u ticket-client:demo-secret \
     -d grant_type=client_credentials \
     --data-urlencode 'scope=tickets.read tickets.write' \
     http://localhost:9000/oauth2/token
   ```

2. Open [Swagger UI](http://localhost:8080/swagger-ui/index.html), click **Authorize**
   and paste the value of `access_token` without quotes or the Bearer prefix.
3. Create a ticket. Copy its returned `id` into the remaining requests.

   ```json
   {
     "description": "No internet connection since 08:00",
     "severity": "Major",
     "ticketType": "Incident",
     "priority": "High",
     "relatedEntity": [{"role": "affectedService", "entity": {"id": "S1", "@referredType": "Service"}}],
     "relatedParty": [{"role": "customer", "partyOrPartyRole": {"id": "P1", "@type": "PartyRef"}}],
     "externalIdentifier": [{"owner": "CRM", "id": "INC-42"}]
   }
   ```

4. Add a note with `{"text":"Restarted router"}`, close the ticket with
   `{"status":"closed","statusChangeReason":"Connection restored"}` and retrieve it
   to inspect `note` and `statusChangeHistory`.

Use `docker compose down` to stop the stack. The database volume persists.
The demo authorization server generates a fresh signing key on startup.
Request a new token after restarting it.

## API scope

All paths are relative to `/tmf-api/troubleTicket/v5`.

| Method | Path | Result |
| --- | --- | --- |
| POST | `/troubleTicket` | 201 with an acknowledged ticket and a Location header |
| GET | `/troubleTicket` | 200 with the tenant's tickets, newest first |
| GET | `/troubleTicket/{id}` | 200 with ticket details |
| PATCH | `/troubleTicket/{id}` | 200 with the closed ticket |
| POST | `/troubleTicket/{id}/note` | 201 with a server-dated note attributed to the JWT subject |

- **Creating tickets.** If you send the same `POST /troubleTicket` request twice
  and both requests succeed, you get two separate tickets. An external identifier
  simply links a ticket to a record in another system, such as a CRM.
- **Closing tickets.** This API uses `PATCH` only to close tickets. Send the request
  body as `application/json`. If you close a ticket again, the API keeps the
  original reason and adds no new entry to the status history.
- **Adding notes.** To add a note, use `POST /troubleTicket/{id}/note`.
  You can also add notes to closed tickets. This project provides a dedicated
  endpoint for adding notes, while the TMF621 specification illustrates this
  operation by updating the ticket with `PATCH`.

GET requires `tickets.read`. POST and PATCH require `tickets.write`.
The JWT claim `tenant_id` controls access independently of the submitted
`relatedParty`. A ticket belonging to another tenant returns 404.
The demo server issues tokens for one tenant. Integration tests exercise multiple tenants.

## Architecture

![Hexagonal architecture of the ticket service, its ports and adapters](docs/architecture/hexagonal-architecture.svg)

Solid arrows show which components use each other. Dashed arrows point from
implementations to the ports they implement. The dotted arrow shows how Spring
delivers events to the listener. The application owns both sets of ports. The domain depends only on Java.

In the Swagger UI workflow, obtain a token with curl and paste it into **Authorize**.
Spring Security verifies the token locally using the authorization server's public keys.

The REST controller implements an interface generated from the OpenAPI specification.
It builds a command or query from the request and the JWT. For example, when adding
a note, the controller gets the note text from the request and the tenant ID and
author from the token.

Each of the five API operations has its own interface in the application layer,
called an **input port**. The controller uses that port to call one of two services.

- The **command service** creates and closes tickets and adds notes.
  Spring runs each operation in a transaction (`@Transactional`).
- The **query service** lists tickets or retrieves the details of a single ticket.
  Spring runs each query in a read-only transaction (`@Transactional(readOnly = true)`).

Spring discovers both services through the `@Service` annotation. When the controller
calls a service method, a Spring proxy starts a transaction or joins an existing one.

The JPA adapter loads only tickets that belong to the tenant identified in the JWT.
It uses the stored data to rebuild the `TroubleTicket` **aggregate**, an object
that combines the ticket data with the rules for changing it. When saving changes,
the adapter preserves the order of notes and status changes.

**Optimistic locking** prevents one update from overwriting another. Suppose the
API processes two updates at the same time. Both read version 3 of a ticket from
the database. The first update saves version 4. The second still uses version 3,
so the API rejects it and returns `HTTP 409 Conflict`.

On startup, Hibernate updates the schema of the local demo database.

### Domain event flow

```text
TroubleTicketCommandService
             │
             ▼
DomainEventPublisher                 ← output port
             △
             ┆ implements
SpringDomainEventPublisher           ← outbound adapter
             │
             ▼
ApplicationEventPublisher            ← Spring event infrastructure
             ⋮
             ⋮ AFTER_COMMIT
             ▼
TroubleTicketEventListener           ← event listener
```

When a ticket is closed for the first time, the aggregate records a
`TroubleTicketClosed` event. The command service asks the repository to save
the ticket and publishes the event through the `DomainEventPublisher` port.
The `SpringDomainEventPublisher` adapter calls `ApplicationEventPublisher.publishEvent()`
while the transaction is still open. Spring handles listener invocation.

The `@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)` annotation
determines when Spring calls `TroubleTicketEventListener.handle()`.

- **On commit**, the listener logs the event type and ID.
- **On rollback**, Spring skips the listener. No ticket closure is logged.

Delivery is local and has no durable retry mechanism.

## Architecture Evolution

The roadmap keeps the five REST operations and their integration tests as a
baseline while the internal architecture evolves. The version numbers below
identify project milestones. The reference specification remains TMF621 v5.0.1.

| Version | Architecture | Key concepts | Status |
| --- | --- | --- | --- |
| v1.0.0 | Layered architecture | Anemic domain model, business logic in services, JPA persistence | Completed |
| v2.0.0 | Hexagonal architecture with Domain-Driven Design (DDD) | Ports and adapters, rich domain model, local domain events | Completed |
| v3.0.0 | Event-driven microservices | Apache Kafka, transactional outbox, asynchronous messaging | Planned |

The **v2.0.0** `TroubleTicket` aggregate now handles creation, closure and
note addition in plain Java. Closing a ticket twice preserves the original
reason and timestamps. Notes remain available after closure. The aggregate
records `TroubleTicketCreated`, `TroubleTicketClosed` and `TroubleTicketNoteAdded`
in memory. Restoring a ticket from storage produces no events.

In **v3.0.0**, the application will store integration events in PostgreSQL in
the same transaction as the ticket changes. A relay will publish them to Kafka
for a separate notification service to consume.

## Maven modules

The four modules in `microservices/trouble-ticket-api` form a single service.

| Module | What does it do? |
| --- | --- |
| `trouble-ticket-domain` | Defines the rules for creating and closing tickets and adding notes. |
| `trouble-ticket-application` | Coordinates the five API operations. It calls the domain logic and decides when to save changes and publish events. |
| `trouble-ticket-adapters` | Handles REST requests, reads and writes data in PostgreSQL, and passes events to Spring. |
| `trouble-ticket-boot` | Wires the components together, configures the service and starts it. It also contains integration and architecture tests. |

The domain module needs only Java 21 at runtime. The application module uses
the domain and two Spring libraries. Spring discovers services through
`spring-context`, and `spring-tx` lets the services declare transaction boundaries.

The `trouble-ticket-boot` module's Maven dependencies put classes from the other
modules on the runtime classpath. Since `TroubleTicketApiApplication` is annotated
with `@SpringBootApplication` and lives in `tmf621.ticket`, Spring scans that package
and its subpackages for components such as `SpringDomainEventPublisher`.

## Build and tests

GitHub Actions runs the [CI workflow](.github/workflows/ci.yml) on pushes to `main`
and pull requests targeting `main`. It builds both services with Java 21 and runs
the integration tests against a temporary PostgreSQL 16 instance managed by Testcontainers.

ArchUnit tests in `trouble-ticket-boot` check that production code across all
four modules follows three architecture rules.

- **The domain** can use only its own code and the `java.*` packages.
- **The application layer** can also use domain code. Its only allowed Spring
  dependencies are `@Service` and `@Transactional` in the service package.
- **Inbound and outbound adapters** must not depend on each other. ArchUnit treats
  the interfaces and models generated from OpenAPI as part of the REST adapter.

Open `TMF621-Trouble-Ticket-API/pom.xml` as a project in IntelliJ IDEA. Set `JAVA_HOME` to JDK 21 and start
Docker for the PostgreSQL Testcontainers tests. Run the Maven wrapper from the root.

```sh
./mvnw clean verify
```

On Windows use `mvnw.cmd clean verify`. To build one service and its dependencies,
add `-pl :trouble-ticket-boot -am` or `-pl :auth-server -am`. The executable
JARs are written to `microservices/trouble-ticket-api/trouble-ticket-boot/target/`
and `microservices/auth-server/target/`, respectively.

## License

This project is licensed under the [Apache License, Version 2.0](LICENSE).
See [Third-party notices](THIRD_PARTY_NOTICES.md) for attribution and licensing
details for the TMF621 specification and Apache Maven Wrapper.

## Disclaimer

This project is an independent open-source implementation of a subset of the
TM Forum TMF621 Trouble Ticket Management API v5.0.1.
TM Forum has no affiliation with this project and has neither endorsed nor certified it.
