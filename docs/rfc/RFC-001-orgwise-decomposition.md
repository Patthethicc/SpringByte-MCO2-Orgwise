# RFC-001 · Orgwise decomposition

These sections cover Aki’s reporting boundary and resilience policy for the group RFC. The [group plan](../MCO2-Microservices-Plan.md) contains the overall decomposition and [Lui’s sections](RFC-001-sections-treasury.md) describe the payment saga.

## §3 · Reporting and analytics

A Finance Head needs a single answer assembled from three owners. Event defines the allocation, Expense tracks requests and approvals, and Treasury records money that actually moved. Reporting joins their published aggregates by event ID. An approved request becomes a completed payment only when Treasury records it. The dashboard cannot update an event budget, approve a request or disburse cash.

Reporting owns snapshots in orgwise_reporting. Its database user can maintain those tables independently of transaction services. Treasury can keep its locks short while Reporting scales its reads or serves saved results. The cost is eventual consistency. Even a fresh aggregation observes the services at slightly different instants. Use report figures as a dated overview and let Treasury check the current state when someone requests payment.

## §5 · Resilience and access

The gateway keeps public URLs stable and resolves service IDs through discovery. It validates credentials on protected routes and forwards the caller’s bearer token. Domain services enforce their own authorization. Internal aggregate endpoints are reachable service-to-service. The gateway closes the equivalent external paths before selecting a route.

Reporting bounds upstream calls and uses circuit breakers. A complete read produces a dated snapshot for the specific report scope. If a dependency is unavailable, Reporting can return that scope’s last complete result with its original time and a stale marker. With no matching history it returns service unavailable. Identity and permission failures are distinct from an outage. The SPA shows freshness alongside the figures.

Payment and budget writes need current state. An unavailable dependency can leave a report readable while a disbursement fails closed. During the defense, compare the report before and during an Expense outage and verify that the treasury balance stays the same after the failed payment.
