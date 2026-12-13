# zero-sum-ledger

A double-entry ledger that is designed to never lose or invent a cent, even under concurrency, network failures and reprocessing.

This is a learning project about the hard parts of financial systems: money correctness, concurrency, idempotency,
event sourcing, reliable messaging and distributed transactions. Every phase has a measurable "done" criterion,
so each guarantee can be tested instead of just claimed.

## The idea

In double-entry bookkeeping, every transaction is a set of entries whose debits equal its credits.
Money never appears or disappears: it only moves. The goal is to keep this rule true when things go wrong:
two requests hit the same account at once, a client retries, Kafka goes down in the middle of a load, or a service fails halfway through a distributed operation.

## Architecture

```mermaid
flowchart LR
    Client -->|HTTP + Idempotency-Key| App[ledger-app]
    App --> DB[(PostgreSQL<br/>ledger, event store, outbox)]
    DB -->|CDC| Deb[Debezium]
    Deb --> Kafka{{Kafka}}
    Kafka --> Notif[notificacao-consumer]
    Kafka <--> Liq[liquidacao-service]
    Kafka -->|saga results| App
```

## Modules

Each module has its own README with details (currently in Portuguese).

| Module | What it is |
| --- | --- |
| [`ledger-domain`](ledger/ledger-domain) | The core, in plain Java: no framework, no database, no messaging. Money, accounts, transactions and entries. An unbalanced transaction cannot be created. |
| [`ledger-app`](ledger/ledger-app) | The executable application: idempotent HTTP API, persistence with concurrency control, event store and projections (CQRS), transactional outbox, and its part in the saga. |
| [`liquidacao-service`](liquidacao-service) | An independent service that settles operations against a simulated external system. It is idempotent and can inject faults (errors, timeouts, slowness) for the saga and chaos tests. |
| [`notificacao-consumer`](notificacao-consumer) | A Kafka consumer of the ledger events. It sends simulated notifications and shows that consumption is idempotent, with retry and a dead-letter topic. |
| [`infra`](infra) | The local environment: database, Kafka, Kafka Connect with Debezium, and Toxiproxy for failure injection. |

<!-- CONFIRM: check that the folder paths in the links above match your repository. -->

## Roadmap

Each phase is done only when its test criterion passes.

| Phase | Topic | Done when |
| --- | --- | --- |
| 0 | Domain modeling | An unbalanced transaction cannot exist, and the domain is tested without a database |
| 1 | Persistence and concurrency | 100 threads making crossed transfers: zero deadlocks, and the total balance of the system is unchanged |
| 2 | Idempotent API | The same request sent 10 times in parallel creates exactly one entry |
| 3 | Event sourcing and CQRS | A deleted projection, rebuilt from events, is identical to the original |
| 4 | Outbox and Debezium | Kafka is stopped in the middle of the load: nothing lost, nothing duplicated |
| 5 | Saga between services | A failure in the last step triggers compensations, and the ledger ends consistent |
| 6 | Reconciliation and chaos | 1 million operations with injected faults, and the reconciliation closes |

Current status: phase 0 (domain modeling) is in progress. The Money value object is done, and the Account domain is next.

## Tech stack

Java 21, Maven (multi-module), Quarkus, PostgreSQL, Kafka, Debezium (Kafka Connect),
Toxiproxy, Docker Compose, Testcontainers, JUnit, AssertJ, ArchUnit and jqwik
(property-based testing). Temporal is an optional comparison in Phase 5.

## Running locally

```bash
cd ledger
./mvnw -pl ledger-domain test    # mvnw.cmd on Windows
```

To stop the environment and delete its volumes: `docker compose down -v`.
