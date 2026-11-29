# Handoff: expense-service and expense pages (Meg)

API contract: `docs/internal-api-contracts.md`. This branch is built on
`codex/aki-reporting-gateway` (which includes `pat-auth`).

## What changed to fit the team setup

* Uses `orgwise-common` for JWT handling, response envelopes, errors and the Feign interceptor.
* Event-facing endpoints now match event-service: `/reserved-amount?eventId=` and `/exists?eventId=`.
* No fallback JWT secret: set `JWT_SECRET` or run the Config Server.
* `title` and `requesterName` sent to treasury are cut to 200 and 100 characters.
* Pages use the shared Axios client and types. Added `/expenses` and `/approvals` to
  `App.tsx` and `NavBar.tsx`.

## Lui

* **Urgent:** simultaneous payments corrupt the treasury balance. `lockMainAccount()` loads the
  account before locking it; read only the ID first, update the mocks and add a concurrency test.
* Descriptions over 200 characters no longer fail because expense-service shortens the title.
  Widening your columns is still reasonable.
* `revert-disburse` retires the reference. In `PendingTransferReconciler.resolvePending`, call
  revert before compensating a stale transfer.
* Remove the fallback JWT secret in your `application.yml`.

## Aki

* The root `pom.xml` listed `api-gateway` and `reporting-service` while their POMs are empty,
  which breaks the whole build. On this branch they are commented out; restore them when pushed.
* Gateway: route `/api/v1/expenses/**` to `lb://expense-service` and deny `/api/v1/internal/**`.
* Reporting aggregates: `/api/v1/internal/expenses/aggregates` and `.../aggregates/events/{id}`.

## Pat

* `config-repo/application.yml` and identity's `application.yml` still have a fallback JWT
  secret, and the bootstrap admin has a default password.

## Rain

* Your calls and `GET /api/v1/internal/events/{id}` match this branch.
* When merging, keep `expense-service` and your two modules in the root `pom.xml`.
* Two `EventFormPage` tests fail and an unused import fails the type check on your branch.
* Remove the fallback JWT secret in your `application.yml`.

## Not verified yet

MySQL, Docker images and Compose, Eureka, a running Config Server, the gateway, and the pages
in a browser.
