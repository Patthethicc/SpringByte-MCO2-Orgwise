# Finance workflow and integration

A member submits an expense against an event. Reviewers approve the request. A Finance Head checks the approved queue and requests payment. Treasury records the transfer and updates the balance. Reporting reads the current event allocations, outstanding reservations and completed disbursements, joining rows by event ID.

## Request flow

```mermaid
flowchart LR
  Client["React SPA or Postman"] --> Gateway["API Gateway"]
  Gateway --> Identity["Identity"]
  Gateway --> Events["Event"]
  Gateway --> Expenses["Expense"]
  Gateway --> Treasury["Treasury"]
  Gateway --> Reports["Reporting"]
  Reports -->|event budgets| Events
  Reports -->|outstanding reservations| Expenses
  Reports -->|balance and completed transfers| Treasury
  Reports -->|complete snapshots| DB[(orgwise_reporting)]
  Treasury -->|mark disbursed or compensate| Expenses
```

Eureka supplies service locations. Config Server serves config-repo. The API entry point is /api/v1 on the gateway. Reporting calls Event’s authenticated list and detail endpoints directly and reads internal aggregates from Expense and Treasury. It owns only its reporting schema. See the [endpoint table](../README.md#gateway-endpoints), [source contracts](internal-api-contracts.md) and [resilience policy](rfc/RFC-001-orgwise-decomposition.md).

## Defense walkthrough

1. Open the gateway Swagger UI. Identify the routes for external callers. Use the Postman gateway checks to show that service-only operations are inaccessible and protected reads need a valid user.
2. Sign in to the SPA as Finance Head. Open Treasury and compare the displayed amount with the Treasury API response. Sign in as an Associate to show personal transfer history.
3. With the Event and Expense implementations online, have the President create an event, the Associate submit an expense, and the required officers approve it. Record the event and approved expense IDs before the payment demo.
4. Read the organization and event reports. Pay the approved expense in the demo environment and refresh both reports. The treasury debit and the increase in completed disbursements for that event should equal the transfer amount.
5. After the last dashboard refresh, use Postman’s “Save last complete report” request and note its time. Stop Expense before requesting another live summary. Refresh Reports and compare the stale figures and time with the last complete read. With no matching history, the service should instead report that the data is unavailable. Try paying a second approved expense and verify that treasury does not debit the account.
6. Restart Expense and wait for discovery and the breaker to recover. Refresh Reports and verify that the fresh result replaces the saved view.

The [Postman collection](../postman/orgwise-mco2.postman_collection.json) contains grouped requests and assertions. Use a fresh demo expense for each successful payment.

## Reporting consistency

Organization reports page through events and fetch each event’s expense aggregate. Treasury determines the amount actually disbursed. Expense determines the approved unpaid amount from approved minus disbursed. The sources can change between calls, so explain the generation time and the distinction between reporting and transaction authorization in the defense.


## Verification on November 29, 2026

- Maven verify passed all 668 backend tests. The frontend passed 163 tests and compiled a production build.

- The integrated Java services ran with the team Eureka and Config Server, all five domain applications, and a local MySQL instance.
- A Finance Head signed into the SPA, viewed Treasury, and opened the finance dashboard. Browser checks showed a fresh report, a saved report during the Expense outage and recovery on a 390 px viewport.
- The Postman gateway and payment folders passed 28 assertions. The Expense outage folder passed six assertions covering exact snapshot figures and time, a 503 payment response, and an unchanged balance.
- MySQL upgraded the snapshot payload from TINYTEXT to LONGTEXT during startup. Multi-event summaries persisted and were readable during the outage.
- The Compose configuration validated. Docker Desktop stopped responding after the local disk filled during the image build. A full container run and the group defense rehearsal remain open.
