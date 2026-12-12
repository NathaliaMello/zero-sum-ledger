# ledger-domain

The core of the ledger, in pure Java: no framework, no database, and no messaging. Here lie the rules ensuring no cent is lost or created out of thin air.

## Responsibilities

- **Money**: exact monetary value (no `double`), with currencyCode and explicit rounding rules.
- **Account (Conta)**: identity, type (asset, liability, etc.), and balance derived from entries.
- **Transaction (Transação)**: set of entries that can only be created if balanced (sum of debits = sum of credits).
- **Entry (Lançamento)**: debit or credit of an amount to an account, immutable once created.
- **Domain Events** (Phase 3): immutable facts serving as the foundation for event sourcing.

## Phases

| Phase | Role of this module |
|-------|---------------------|
| 0 · Domain modeling | Main deliverable |
| 3 · Event sourcing + CQRS | Defines events and aggregate reconstruction from them |
| 6 · Reconciliation and chaos | Invariants verified with property-based testing (jqwik) |

## Definition of Done (Phase 0)

> Unbalanced transactions cannot exist; domain tested without database.

- It is impossible to instantiate an unbalanced `Transaction`: constructor or factory rejects it.
- Tests run solely with JUnit and AssertJ, without any infrastructure.
- Architecture tests (ArchUnit) guarantee that the module does not depend on frameworks or infrastructure.

## How to test

```bash
mvn -pl ledger-domain test   # from ledger/
```
