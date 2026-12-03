# Orgwise Business Impact Brief

**MCO2 deliverable 4** · Group: Pat, Rain, Meg, Lui, Aki · December 2026

Orgwise runs the money side of a student organization: officers plan event budgets, members file
expense requests, three officers approve them in stages, the Finance Head pays them out of the
treasury, and the officers read finance reports. This brief explains what the business gains from
moving the MCO1 monolith to five microservices, what each service is for, what members see when
something fails, and what the move costs.

## 1. The business scenario

All figures below are estimates for a mid-sized university organization. The assumptions are
stated so the panel can check them.

| Assumption | Value |
| --- | --- |
| Active members filing expenses | 150 |
| Officers using the approval and treasury screens | 10 |
| Events per academic year | 30 |
| Annual budget moved through the treasury | ₱600,000 (the demo starts the treasury at ₱100,000) |
| Expense requests per year | about 600, roughly 20 per event |
| Peak periods | the two weeks before a major event and the end-of-term liquidation deadline, when about 40% of the year's requests arrive |

**The pain in MCO1.** Everything ran in one process with one database. The reports page ran more
than ten `SUM` queries in the same JVM and connection pool as the code that moves money. At
liquidation time, officers refresh reports at the same moment members submit and officers pay, so
the slowest workload slowed the most important one. Any change, even to a report label, meant
redeploying the code that pays people. And a crash anywhere stopped everything: members could not
even see their request status.

## 2. Business value of the migration

**Peak-period resilience.** Reporting now runs in its own service with its own database user and
connection pool, and it stores complete report snapshots. A burst of report refreshes during
liquidation no longer competes with payments. If peak load ever outgrows one instance, the read-heavy
service can get a second instance without copying treasury, because the gateway routes through
Eureka with client-side load balancing.

**Independent, faster releases.** Approval policy is the part that changes most: thresholds, stages
and who approves what. That logic now lives only in expense-service, and the threshold
(`major-threshold: 5000.00`) is served by the Config Server. A policy change is one restart of one
service, or no code change at all for a new threshold. The treasury code that moves money is not
redeployed when the approval rules change, so it is retested less often and stays stable.

| Change | MCO1 | MCO2 |
| --- | --- | --- |
| Raise the major-expense threshold | Code change, full rebuild, whole app down for the restart | Edit `config-repo/expense-service.yml`, restart expense-service only |
| New report column | Redeploy everything, including payments | Redeploy reporting-service only |
| Fix in the approval queue | Payments unavailable during the deploy | Treasury and reports stay up |

**Lower downtime cost.** The cost of an outage is mostly officers' and members' time, plus late
reimbursements to members who paid from their own pocket. Estimate for one 4-hour outage during a
peak week:

| Item | Monolith (everything down) | Microservices (one service down) |
| --- | --- | --- |
| Officer time lost (10 officers × 4 h × ₱150/h opportunity cost) | ₱6,000 | about ₱1,500: only the work that needs the failed service stops |
| Delayed reimbursements (about 25 requests averaging ₱1,800 = ₱45,000 held back) | All 25 delayed | Only payments are blocked if expense or treasury is down; filing, approving and reports continue |
| Re-entry and reconciliation after the outage | Manual check of every request in flight | None: each failed payment is refunded automatically and recorded as `FAILED` |

The direct peso cost is small because this is a student organization, but late reimbursements are a
real burden on members who fronted the money, and a finance system that loses track of a payment
costs the organization trust. The bigger saving is the reconciliation work that the saga removes.

## 3. Business capability mapping

Each service supports one business function and keeps the MCO1 rules for that function.

| Service (owner) | Business capability | MCO1 rules it preserves |
| --- | --- | --- |
| identity-service (Pat) | Member onboarding and officer roles | Self-registration creates an Associate only; only an Admin assigns roles or deactivates accounts; deactivated accounts cannot log in; passwords are stored with BCrypt; the JWT carries the role every other service checks |
| event-service (Rain) | Event planning and budget allocation | Only the President or an Admin creates, edits or deletes events; the planned budget is the spending cap; a budget cannot be lowered below what is already reserved; an event with expense requests cannot be deleted |
| expense-service (Meg) | Expense filing and approval | Finance Head, then Operations Head, then President for major requests (₱5,000 and above); reimbursements need the Finance Head only; a rejection at any stage ends the request; an event's reservations never exceed its planned budget; members see and edit only their own drafts |
| treasury-service (Lui) | Paying approved expenses and keeping the ledger | Only the Finance Head disburses; only `APPROVED` requests are paid; each request is paid at most once; the balance never goes negative; every attempt is recorded in an append-only ledger |
| reporting-service (Aki) | Financial oversight for officers | Summary and per-event reports for the Finance Head, President and Admin; figures come from the services that own them, not from a copy of their tables |

The split also restores a real financial control. In MCO1 the code that approved spending could also
move money. Now expense-service can only ask treasury to mark a request paid, and only treasury
debits the balance: approving and paying are separate duties, as they are in any audited finance team.

## 4. Customer and operational impact of failures

"Customers" here are the members waiting for reimbursement and the officers using the system. The
rule behind every fallback: **reads may degrade, but anything that moves money or commits budget
fails closed.** A member would rather wait an hour than be paid twice or have the treasury go
negative.

| What fails | What the member or officer sees | Fallback in the code | Why this is the right trade-off |
| --- | --- | --- | --- |
| Expense service during a payment | The Finance Head gets a clear "service unavailable" message; the balance is unchanged | Treasury's circuit breaker fails closed. If the debit already happened, the saga refunds it and records the transfer as `FAILED` | No money leaves without the expense being marked paid. No manual reconciliation is needed |
| Event service while a member saves a draft | "Service unavailable, try again"; nothing is saved | Expense fails closed with `503` before taking any lock | Saving without the budget check could overspend an event. A short retry is cheaper than an overspent event |
| Expense service while the President edits or deletes an event | Budget cuts and deletions are refused until it is back | Event fails closed with `503` | Cutting a budget below existing reservations would break commitments already made to members |
| Identity service | Members keep working with their current login | Expense uses the verified JWT; the username stands in for the full name | Approvals keep moving during an identity outage. Accepted risk: an officer whose role changed keeps the old role until the token expires (8 h) |
| Expense, event or treasury while officers read reports | The last complete report, marked as stale, with the time it was made | Reporting serves the stored snapshot with `stale: true` | Officers can still plan and answer questions; the stale label stops them treating old figures as current |
| Treasury | Payments are unavailable; filing and approvals continue | Requests stay `APPROVED` in the Finance Head's queue | Nothing is lost; payment resumes when treasury is back |

Circuit breakers also protect the services that are still up. After five calls with at least a 50%
failure rate, the breaker opens for ten seconds, so a slow dependency cannot tie up every thread of
its callers. Without that, one slow service at peak time would spread into a full outage, which is
exactly the monolith's failure mode.

## 5. Trade-offs

Microservices are not free, and for a single organization they are a deliberate choice.

| Cost | Estimate | How we contain it |
| --- | --- | --- |
| Hosting: 8 JVMs plus MySQL need about 4–6 GB RAM instead of about 1 GB | About ₱2,500–3,500 per month for a 6–8 GB cloud VM, against about ₱600–900 for the monolith: roughly ₱25,000–31,000 more per year | Each JVM is capped (`-Xmx384m` locally, `MaxRAMPercentage` in Docker); everything still fits on one VM with Docker Compose |
| Complexity: a payment is now a saga across two services, not one transaction | More code and more tests (the treasury saga alone has dedicated compensation tests) | Saga steps are idempotent by transfer reference, so retries are safe |
| Eventual consistency in reports | Figures can be seconds old, or older during an outage | Every report shows when it was generated and whether it is stale |
| Monitoring and debugging across 8 processes | More logs to read; one request crosses several services | Health endpoints on every service, the Eureka dashboard, and one gateway entry point |
| Team coordination | Contracts must be agreed before coding | `docs/internal-api-contracts.md` is the single contract; each service has one owner |

**Why the benefits outweigh the costs for Orgwise.** The extra hosting is about ₱2,100–2,600 a
month, which is small next to a ₱600,000 annual budget (under 5%). In return, the organization's
money is handled by a small service that is rarely redeployed and that cannot be slowed down by
reports. Approval policy can change in minutes instead of a full release. And an outage now affects
one function instead of the whole organization. For a system whose job is to hold members' money
safely, isolating payments is worth the extra cost. If the organization were smaller and its
policies never changed, the monolith would be the cheaper and reasonable choice. We state that
openly as the condition under which this decision should be revisited.
