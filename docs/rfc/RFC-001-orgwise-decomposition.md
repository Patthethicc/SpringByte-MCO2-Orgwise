# RFC-001: Decomposing Orgwise into bounded contexts

**Status:** Accepted architecture baseline · **Authors:** Pat, Rain, Meg, Lui, Aki · **Updated:** 2026-11-29

This is the consolidated architecture decision for Orgwise MCO2. Member contributions remain in their respective section RFCs; the Events contribution is summarized here and expanded in [RFC-002-sections-events.md](RFC-002-sections-events.md). Treasury's saga is retained as described in [Lui's contribution](RFC-001-sections-treasury.md).

## §1 Problem: Why break up the monolith

The MCO1 application puts event planning, expense approval, money movement, identity and reporting in one deployable and one shared database. That arrangement creates several concrete risks:

- **Shared database and unclear ownership.** Multiple services read and mutate the same expense and event records. A schema change in one workflow can break unrelated logic, and repository access spreads invariants across classes.
- **Shared failure domain.** A slow report aggregation, exhausted connection pool or defect can affect approval and treasury operations in the same process. A reporting load spike should not delay an expense approval or a ledger write.
- **Tight deployment coupling.** Approval policy changes frequently, while identity, events and treasury have different change rates. The monolith forces unrelated code to build, release and scale together.
- **Different scaling profiles.** Reporting is read-heavy, expense approval is workflow-oriented, and treasury makes relatively few high-integrity writes. A single scaling profile wastes capacity or harms latency.
- **Different security needs.** Passwords and role administration, event budgets, requester data and the financial ledger require different access boundaries. A shared process and database increase the blast radius of a compromised account.

## §2 Goals and non-goals

**Goals:** preserve MCO1 business rules; assign each domain's records to one service and one database schema; allow independent deployment and scaling; enforce authorization in services; use Feign for synchronous service calls with Resilience4J; fail closed for budget-sensitive and money-moving writes; allow stale reporting reads where defined; and provide one gateway entry point with service discovery and centralized configuration.

**Non-goals:** event sourcing, a message broker, distributed transactions/XA, multi-organization tenancy, real bank integrations, refresh-token design, notifications absent from MCO1, and rewriting all domain workflows as part of infrastructure work.

## §3 How the service boundaries were selected

Domain-driven design informed the boundaries through aggregate ownership, a shared vocabulary within each context, and the consistency boundary each workflow needs. Each context owns its writes and schema; other services use IDs, snapshots and internal APIs rather than cross-database access.

| # | Bounded context / service | Owned aggregate or data | Why independent; rejected split |
|---|---|---|---|
| 1 | **Identity & Access** / `identity-service` | Officer and role | Handles accounts, credentials and token issuance. Other services need identity claims, not password hashes. A separate profile service would divide one account lifecycle without a useful boundary. |
| 2 | **Events & Budget Allocation** / `event-service` | Event, including planned budget | Owns event planning and lifecycle. The planned budget is the spending cap. Events exist before expenses and remain meaningful independently of approval requests. Merging event lifecycle into expense approval would recreate shared ownership; splitting the event and its budget would divide one invariant. |
| 3 | **Expense Approval Workflow** / `expense-service` | ExpenseRequest, approval stages, reservations | Owns request states, threshold classification and reservation logic. Approval is the core changing workflow. A separate approval service would distribute one request state machine across services; treasury stays separate to maintain separation of duties. |
| 4 | **Treasury & Ledger** / `treasury-service` | TreasuryAccount and TransferRecord | Owns balances and transfer audit records; debit and ledger insertion are a local ACID operation. Splitting account from ledger would make that operation distributed. Lui's saga preserves debit, pending transfer, expense disbursement, completion, compensation/refund, failed record and reconciliation. |
| 5 | **Reporting & Analytics** / `reporting-service` | Read projections/snapshots | Isolates heavy aggregation from transactional workloads and can expose explicitly stale reads when a source is down. It owns no write-side business invariant, so it should not be folded into a transactional service. |

For the Events context, the Event aggregate owns planned budget and lifecycle. Expense requests own reservations. Event Service asks Expense Service for the reserved amount before a budget reduction and asks whether requests exist before deletion. That dependency crosses the service boundary through Feign; it never reads the Expense database. The check is synchronous and fail-closed: if it cannot be completed, the sensitive change does not proceed. A concurrent reservation can still race with the budget update unless Expense Service serializes reservations against budget changes; the agreed integration contract must define that coordination. This service boundary does not claim a cross-service transaction.

Rejected alternatives include a standalone notification service (no MCO1 notification behavior), a separate officer profile service (same account lifecycle), and a separate expense approval engine (same request aggregate and state transitions).

## §4 Consistency across services

Cross-context relationships use IDs and snapshots rather than JPA relations. Expense reservations consult the event's planned budget through Feign and use the Expense Service's local event lock. Event budget changes and event deletion consult Expense Service through Feign and fail closed. Treasury's disbursement saga and compensation/reconciliation are documented in Lui's contribution and remain the architecture baseline.

## §5 Resilience policy

Reporting reads may serve a marked stale snapshot. Writes that move money or guard budget invariants fail closed: unavailable dependencies produce a 503 and no local change. Circuit-breaker and timeout defaults belong in centralized configuration; service-specific settings remain locally overridable.

## §6 Security

Identity issues HS256 JWTs containing subject, role and officer ID. The gateway validates tokens and blocks `/api/v1/internal/**`; every service independently validates bearer tokens. Feign calls forward caller JWTs. Role checks remain in backend controllers/services. Internal APIs are reachable only to authenticated callers in the service network.

## §7 Accepted trade-offs

The architecture adds processes and startup coordination, accepts eventual consistency in reporting and a brief pending state in the treasury saga, and requires explicit downstream failure handling. Independent ownership, least-privilege schemas, fault isolation and scaling by workload justify those costs. These are architectural decisions, not a claim that all sibling services are implemented in this checkout.

## Reporting notes for the defense


A Finance Head needs a single answer assembled from three owners. Event defines the allocation, Expense tracks requests and approvals, and Treasury records money that actually moved. Reporting joins their published aggregates by event ID. An approved request becomes a completed payment only when Treasury records it. The dashboard cannot update an event budget, approve a request or disburse cash.

Reporting owns snapshots in orgwise_reporting. Its database user can maintain those tables independently of transaction services. Treasury can keep its locks short while Reporting scales its reads or serves saved results. The cost is eventual consistency. Even a fresh aggregation observes the services at slightly different instants. Use report figures as a dated overview and let Treasury check the current state when someone requests payment.

### Resilience and access

The gateway keeps public URLs stable and resolves service IDs through discovery. It validates credentials on protected routes and forwards the caller’s bearer token. Domain services enforce their own authorization. Internal aggregate endpoints are reachable service-to-service. The gateway closes the equivalent external paths before selecting a route.

Reporting bounds upstream calls and uses circuit breakers. A complete read produces a dated snapshot for the specific report scope. If a dependency is unavailable, Reporting can return that scope’s last complete result with its original time and a stale marker. With no matching history it returns service unavailable. Identity and permission failures are distinct from an outage. The SPA shows freshness alongside the figures.

Payment and budget writes need current state. An unavailable dependency can leave a report readable while a disbursement fails closed. During the defense, compare the report before and during an Expense outage and verify that the treasury balance stays the same after the failed payment.
