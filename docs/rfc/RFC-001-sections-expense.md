# RFC-001 sections owned by Meg (to merge into RFC-001-orgwise-decomposition.md)

## §3, context #3: Expense Approval Workflow → expense-service

**Owns:** the `ExpenseRequest` aggregate: type, level, the three approval stages, status and
budget reservation.

**Why it is a service.** This is the core domain. The finance → operations → president state
machine, the minor/major threshold and the reservation rule are the parts of Orgwise most likely
to change with organization policy, so they should be deployable on their own. In MCO1,
`ExpenseRepository` was used by five classes, so nobody owned the expense table. Now only
expense-service touches it, and other services use a documented API.

**Why it is not merged with its neighbours.**

* *Events:* events are planned and edited by the president on a different lifecycle and exist
  without expenses. Merging them would recreate the shared tables.
* *Treasury:* approving is not paying. Expense-service never moves money, which mirrors the
  approver/disburser separation of duties. Treasury only asks it to mark a request paid.
* *A separate approval service:* stages are the expense's own state. Splitting them would make
  every decision a distributed transaction.

**Language.** To Identity an officer is an account. Here it is a requester or approver, so the
service stores `requesterId` plus username and name snapshots, and approver usernames.
Snapshots keep history as it was even if a name changes later.

## §4 Consistency: event budget reservation

**Invariant.** The total of an event's non-rejected event expenses (drafts included) must not
exceed its planned budget. Creating or editing a draft reserves; deleting it or rejecting the
request releases.

**Problem.** MCO1 locked the event row and summed expenses in one transaction. The event and the
expenses now live in different databases.

**Design.**

1. Read `plannedBudget` from event-service through Feign. If that fails, return `503` and change
   nothing (fail closed). The call is made before locking, so no lock waits on the network.
2. Lock the event's row in `event_budget_locks` with `PESSIMISTIC_WRITE`. A missing row is first
   inserted in its own transaction, so concurrent first drafts cannot abort each other.
3. Sum the reservations, excluding the expense being edited, and reject with `409` if the new
   amount does not fit. Commit releases the lock.

These transactions use `READ_COMMITTED`. MySQL's default `REPEATABLE_READ` could let a waiting
transaction sum from a snapshot taken before the previous lock holder committed, and overspend.

**Disbursement re-check.** MCO1 blocked payment if an event's reservations exceeded its budget.
`disburse` keeps that check with the same lock.

**Remaining gap (accepted).** The planned budget is read before the lock and owned by another
service. If the president lowers or deletes an event at the same moment a draft is saved, both
can succeed. event-service reads the reserved amount before lowering a budget (and checks for expenses before deleting), which narrows the window but
cannot close it without a distributed lock. The disbursement re-check stops money from leaving
for an over-committed event; a deleted event makes disbursement fail.

**Saga step 2.** `disburse` is idempotent by transfer reference. `revert-disburse` also
retires the reference, so a `disburse` request that timed out and arrives after the
compensation is refused instead of marking a refunded expense as paid.

## Resilience for this service

| Call | If the dependency is down |
|---|---|
| expense → event | Fail closed: `503`, nothing changes |
| expense → identity | Continue with the verified JWT; the username stands in for the full name |

**Trade-off of the identity fallback:** while identity-service is down, an officer deactivated or
given a new role after their token was issued can still act until the token expires.
