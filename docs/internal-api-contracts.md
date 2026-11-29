# Orgwise internal API contracts

Owner: Meg (expense-service). Change a contract here first, then in code.

## Rules for every internal endpoint

* Paths start with `/api/v1/internal/**`. The gateway **must block them** from outside.
* Callers send a JWT: either the user's own token (forwarded by Feign) or a `SERVICE` token.
* Success bodies are **raw JSON DTOs** (no `ApiResponseDTO` envelope).
* Error bodies: `{ "timestamp", "status", "error", "message", "path", "details"? }`.
* Money is a JSON number in PHP. Unknown fields must be ignored by clients.
* `401` no/invalid token, `403` wrong role, `503` a dependency is down (nothing was changed).

## expense-service (provider)

| Call | Allowed roles | Used by |
|---|---|---|
| `GET /api/v1/internal/expenses/{id}` | FINANCE_HEAD, SERVICE | treasury |
| `GET /api/v1/internal/expenses?status=APPROVED` | FINANCE_HEAD, SERVICE | treasury |
| `POST /api/v1/internal/expenses/{id}/disburse` | FINANCE_HEAD, SERVICE | treasury |
| `POST /api/v1/internal/expenses/{id}/revert-disburse` | FINANCE_HEAD, SERVICE | treasury |
| `GET /api/v1/internal/expenses/reserved-amount?eventId=` | PRESIDENT, FINANCE_HEAD, SERVICE | event |
| `GET /api/v1/internal/expenses/exists?eventId=` | PRESIDENT, FINANCE_HEAD, SERVICE | event |
| `GET /api/v1/internal/expenses/aggregates` | FINANCE_HEAD, SERVICE | reporting |
| `GET /api/v1/internal/expenses/aggregates/events/{eventId}` | FINANCE_HEAD, SERVICE | reporting |

### ExpenseSnapshot (get, list, disburse, revert)

```json
{ "id": 5, "title": "Venue deposit", "description": "Venue deposit", "amount": 2500.00,
  "status": "APPROVED", "type": "EVENT_EXPENSE", "level": "MINOR",
  "requesterId": 7, "requesterUsername": "ana", "requesterName": "Ana Reyes",
  "eventId": 3, "transferReference": null }
```

`title` is the description (MCO1 expenses have no separate title), cut to 200 characters with a
trailing "…"; `requesterName` is cut to 100. These match treasury's column sizes.
`description` is always complete. `level` and `eventId` may be null.
Unknown ID: `404`.

### DisbursementCommand (disburse, revert)

```json
{ "transferReference": "uuid", "amount": 2500.00, "disbursedById": 2, "disbursedByUsername": "finance" }
```

`transferReference` (max 100 chars) and `amount` are required.

**disburse** sets `DISBURSED` and stores the reference.

* Same reference again: `200`, no change (idempotent).
* `409`: not `APPROVED`; disbursed by another reference; amount differs from the expense;
  the reference was already reverted; or the event's reservations exceed its planned budget.
* `503`: the expense has an event and event-service is unreachable.

**revert-disburse** returns the expense to `APPROVED` only if this reference disbursed it.
Otherwise it is a no-op `200`. Either way the reference is **retired**: a late `disburse`
with it gets `409`. A retry must use a new reference. Idempotent.

### Reserved amount and exists (bare JSON values)

`GET .../reserved-amount?eventId=3` returns a number such as `7500.00`.
`GET .../exists?eventId=3` returns `true` or `false`.

The amount sums every `EVENT_EXPENSE` of the event that is not `REJECTED`, **drafts included**.
`exists` is true if any expense of any type or status references the event.
event-service must **fail closed** (503) if these calls fail.

### Aggregates

`GET .../aggregates`

```json
{ "requested": 0, "approved": 0, "disbursed": 0, "reimbursements": 0,
  "eventExpenses": 0, "minorEventExpenses": 0, "majorEventExpenses": 0 }
```

`GET .../aggregates/events/{eventId}` (planned budget and remaining come from event-service)

```json
{ "eventId": 3, "reserved": 0, "requested": 0, "approved": 0, "disbursed": 0 }
```

An event with no expenses returns zeros. `approved` includes `DISBURSED`.

## What expense-service expects from others

### event-service (Rain): `GET /api/v1/internal/events/{id}`

```json
{ "id": 3, "plannedBudget": 10000.00 }
```

`404` if unknown. Must accept ASSOCIATE (drafts), FINANCE_HEAD and SERVICE (disbursement).
If it fails, expense-service **fails closed** with `503`.

## identity-service internal API (Pat)

| Call | Response |
|---|---|
| `GET /api/v1/internal/officers/{username}` | raw `OfficerDTO` (no envelope) |
| `GET /api/v1/internal/officers/by-id/{id}` | raw `OfficerDTO` (no envelope) |

```json
{ "id": 7, "username": "ana", "fullName": "Ana Reyes", "email": "ana@example.com",
  "role": "ASSOCIATE", "active": true,
  "createdAt": "2026-11-01T00:00:00Z", "updatedAt": "2026-11-01T00:00:00Z" }
```

Any valid token (user or `SERVICE`), no role restriction. Unknown officer: `404` with the shared
error body. expense-service uses the by-username call. If identity-service is **down**, it
trusts the verified JWT (`sub`, `officerId`) and shows the username as the name.

### JWT (Pat)

HS256, key = Base64-decoded `jwt.secret`. Claims: `sub` (username), `role`
(`ASSOCIATE`, `FINANCE_HEAD`, `OPERATIONS_HEAD`, `PRESIDENT`, `ADMIN`, `SERVICE`;
a `ROLE_` prefix is accepted) and numeric `officerId` (absent on service tokens).

## expense-service public API (through the gateway)

Responses use `{ "success", "message", "data", "timestamp" }`.
Pages use `{ "content", "page", "size", "totalElements", "totalPages" }`.

| Endpoint | Role |
|---|---|
| `POST /api/v1/expenses` (201) | ASSOCIATE |
| `PUT /api/v1/expenses/{id}`, `DELETE /api/v1/expenses/{id}` | ASSOCIATE (own drafts) |
| `POST /api/v1/expenses/{id}/submit` | ASSOCIATE (own drafts) |
| `GET /api/v1/expenses/{id}` | ASSOCIATE (own only) |
| `GET /api/v1/expenses?page&size&type&eventId&requester&status&level&fromDate&toDate` | ASSOCIATE (own) and reviewers (own queue) |
| `POST /api/v1/expenses/{id}/decision` `{ "approve": true, "comment": "" }` | FINANCE_HEAD, OPERATIONS_HEAD, PRESIDENT |

For reviewers, `status` is ignored: they always get their current approval queue.
