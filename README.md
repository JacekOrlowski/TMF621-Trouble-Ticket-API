# TMF621 Trouble Ticket API

[![CI](https://github.com/JacekOrlowski/TMF621-Trouble-Ticket-API/actions/workflows/ci.yml/badge.svg?branch=main&event=push)](https://github.com/JacekOrlowski/TMF621-Trouble-Ticket-API/actions/workflows/ci.yml)
![Java 21](https://img.shields.io/badge/Java-21-orange)
![Spring Boot 3.5.8](https://img.shields.io/badge/Spring%20Boot-3.5.8-brightgreen)
![PostgreSQL 16](https://img.shields.io/badge/PostgreSQL-16-blue)
[![License: Apache 2.0](https://img.shields.io/badge/License-Apache%202.0-blue)](LICENSE)

A tenant-scoped trouble ticket service built with Java 21, Spring Boot 3.5,
PostgreSQL 16 and OAuth2 client credentials. It implements a **subset** of
[TMF621 v5.0.1](microservices/trouble-ticket-api/trouble-ticket-adapters/src/main/resources/openapi/TMF621-Trouble_Ticket-v5.0.1.oas.yaml).
The [application contract](microservices/trouble-ticket-api/trouble-ticket-adapters/src/main/resources/static/openapi/trouble-ticket.yaml)
drives both OpenAPI Generator and Swagger UI.

## Try it locally

Run `docker compose up --build` from the repository root. Docker publishes
PostgreSQL on port 5432, the authorization server on 9000 and the API on 8080
on the loopback interface. To override demo credentials, edit `.env` or copy `.env.example`
to `.env` if it does not exist. Use these defaults only for local testing.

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

The original specification illustrates adding a note with JSON Patch at
`/note`. This demo reserves PATCH for closing with `application/json` and
provides the dedicated note endpoint as an extension. Closing a ticket twice
preserves the original reason and history. Notes may be added after closure.
External identifiers are references. Each successful create request creates a new ticket.

GET requires `tickets.read`. POST and PATCH require `tickets.write`.
The JWT claim `tenant_id` controls access independently of the submitted
`relatedParty`. A ticket belonging to another tenant returns 404.
The demo server issues tokens for one tenant. Integration tests exercise multiple tenants.

## Architecture

```mermaid
flowchart TD
    Client["API client (curl)"]
    Swagger["Swagger UI"]
    Auth["OAuth2 authorization server :9000"]

    subgraph API["Trouble Ticket API :8080"]
        Security["Spring Security"]
        Controller["TroubleTicketController"]
        Transactions["Input ports · Transactional decorators"]
        Services["Command and query services"]
        Aggregate["TroubleTicket aggregate"]
        Repository["JPA persistence adapter"]
        Publisher["Spring event publisher"]
        Listener["After-commit listener"]

        Security -->|Validate JWT and check scopes| Controller
        Controller -->|Commands and queries| Transactions
        Transactions --> Services
        Services --> Aggregate
        Services -->|TroubleTicketRepository| Repository
        Services -->|DomainEventPublisher| Publisher
        Publisher -.->|After transaction commit| Listener
    end

    DB[("PostgreSQL 16 :5432")]
    Client -->|Request JWT with client credentials| Auth
    Client -->|Bearer JWT| Security
    Swagger -->|Bearer JWT| Security
    Security -.->|Fetch public keys via JWKS| Auth
    Repository -->|Hibernate| DB
```

In the Swagger UI workflow, obtain a token with curl and paste it into **Authorize**.
Spring Security verifies the token locally using the authorization server's public keys.

The REST adapter implements the generated OpenAPI interface. It maps validated
requests and JWT claims to commands and queries. The boot module registers two
transactional decorators as the implementations of the five input ports.
Each command runs in one transaction. Queries use read-only transactions.

The JPA adapter restores the aggregate from tenant-scoped queries and updates
managed entities, preserving optimistic locking and ordered collections.
A concurrent edit returns HTTP 409. Hibernate updates the local demo schema on startup.

## Architecture Evolution

The roadmap keeps the five REST operations and their integration tests as a
baseline while the internal architecture evolves. The version numbers below
identify project milestones. The reference specification remains TMF621 v5.0.1.

| Version | Architecture | Key concepts | Status |
| --- | --- | --- | --- |
| v1.0.0 | Layered architecture | Anemic domain model, business logic in services, JPA persistence | Completed |
| v2.0.0 | Hexagonal architecture with Domain-Driven Design (DDD) | Ports and adapters, rich domain model, local domain events | In progress |
| v3.0.0 | Event-driven microservices | Apache Kafka, transactional outbox, asynchronous messaging | Planned |

The **v2.0.0** `TroubleTicket` aggregate now handles creation, closure and
note addition in plain Java. Closing a ticket twice preserves the original
reason and timestamps. Notes remain available after closure. The aggregate
records `TroubleTicketCreated`, `TroubleTicketClosed` and `TroubleTicketNoteAdded`
in memory. Restoring a ticket from storage produces no events. The Spring
adapter passes events to `ApplicationEventPublisher` within the transaction.
The listener logs only the event type and ID after commit. Delivery is local
and has no durable retry mechanism.

In **v3.0.0**, the application will store integration events in PostgreSQL in
the same transaction as the ticket changes. A relay will publish them to Kafka
for a separate notification service to consume.

## Maven modules

The `microservices/trouble-ticket-api` parent builds four modules.

| Module | Current responsibility |
| --- | --- |
| `trouble-ticket-domain` | Ticket lifecycle, notes, value objects and restoration of saved state. Depends only on Java 21 at runtime. |
| `trouble-ticket-application` | Five use case ports, command and query services, immutable results, repository and event publisher ports. Depends only on the domain module at runtime. |
| `trouble-ticket-adapters` | Inbound REST adapter, OpenAPI generation, MapStruct, outbound JPA and Spring event adapters. |
| `trouble-ticket-boot` | Composition root, transactional decorators, runtime configuration and integration tests. |

## Build and tests

GitHub Actions runs the [CI workflow](.github/workflows/ci.yml) on pushes to `main`
and pull requests targeting `main`. It builds both services with Java 21 and runs
the integration tests against a temporary PostgreSQL 16 instance managed by Testcontainers.

ArchUnit tests in `trouble-ticket-boot` check production classes across all four
ticket modules. The domain can use only its own types and `java.*`. The application
can also use domain types. Inbound and outbound adapters must remain independent
of each other. The generated OpenAPI interfaces and models belong to the inbound side.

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
