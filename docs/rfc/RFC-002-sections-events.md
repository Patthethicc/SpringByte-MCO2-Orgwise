# RFC-002: Events & Budget Allocation

**Contribution to RFC-001, bounded context #2** · **Status:** implemented locally; downstream contract proposed pending Meg's confirmation.

## Context and ownership

`event-service` owns the Event aggregate and `orgwise_event` schema. Event fields are name, description, location, date and planned budget. The President plans, edits and retires events. Planned budget is the event's spending cap; it is not an expense reservation or ledger balance. Events exist before requests are submitted and have a lifecycle independent of approval stages.

## Decision

Keep event planning in Event Service and expense requests/reservations in Expense Service. Do not use a cross-service JPA relationship or read Expense Service's database. Event Service calls Expense Service over OpenFeign for reservation-sensitive changes. Public event responses use DTOs and the standard `{success,message,data,timestamp}` envelope; internal `GET /api/v1/internal/events/{id}` returns a raw `{id,plannedBudget}` snapshot for Expense Service.

Before lowering planned budget, Event Service reads the currently reserved amount. It rejects the update when the new cap would be below reservations. Before deletion, it checks whether any expense requests exist and rejects deletion if so. Both checks fail closed: a timeout, unavailable service or open circuit returns 503 and does not mutate the event. Missing event is 404; an invalid business operation is 409; input validation is 400.

## Proposed Expense Service contract

The Expense module and `docs/internal-api-contracts.md` are empty in this checkout. Event Service isolates these proposed routes in `ExpenseClient`; no change was made to Meg's contract file.

| Method | Proposed path | Request | Raw response | Intended meaning |
|---|---|---|---|---|
| GET | `/api/v1/internal/expenses/reserved-amount?eventId={id}` | Query `eventId` | JSON decimal, e.g. `15000.00` | Sum of active budget reservations that must be covered by the planned budget. Meg must confirm the relevant statuses and decimal shape. |
| GET | `/api/v1/internal/expenses/exists?eventId={id}` | Query `eventId` | JSON boolean | True if any expense request exists, including historical requests, consistent with delete prohibition. |

Successful responses are raw values. If Meg chooses an envelope or different routes/semantics, only the isolated Feign mappings and DTOs should change. Caller JWT forwarding follows the Treasury pattern. Service-to-service `SERVICE` tokens need confirmation if the caller has no user JWT.

## Consistency and consequences

The check and local Event update are not one distributed transaction. Expense Service must serialize its reservation decision against the latest Event budget, as described in RFC-001; otherwise a concurrent reservation can race with a budget reduction. The current Event implementation makes no claim to eliminate that distributed race. Fail-closed checks preserve safety during dependency outages at the cost of temporarily blocking budget reductions and deletions. Creation and reads do not require Expense Service.

## Implementation status

Event Service provides paginated CRUD, validation, President/Admin write authorization, a raw internal event snapshot, a MySQL-owned schema, H2 test configuration, JWT validation, Eureka registration and fail-closed Feign fallbacks. The Expense contract and sibling service remain integration work. No MCO1 tag or source is present in this checkout, so field selection follows the MCO2 plan and the expected event/budget domain.
