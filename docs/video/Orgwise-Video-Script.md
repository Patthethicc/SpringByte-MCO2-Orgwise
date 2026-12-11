# Orgwise: video voiceover script

For `orgwise-codebase-walkthrough.mp4`. Total length 32:49, 71 scenes.

## How to record

- The video has no sound. Play it and read each block when its timestamp comes up.
- The scene number is in the bottom right corner of each slide. Live demo parts show a caption at the bottom instead.
- The timing allows about 150 words per minute. If you finish early, pause until the next scene.
- It is easiest to record one chapter at a time, then line each recording up with its start time.

## Chapters

| Starts at | Chapter | Length |
|---|---|---|
| 00:00 | 0. Introduction | 01:27 |
| 01:27 | 1. Architecture | 01:35 |
| 03:02 | 2. Infrastructure | 01:01 |
| 04:03 | 3. Shared library | 02:09 |
| 06:12 | 4. API Gateway | 01:54 |
| 08:06 | 5. Identity service | 02:48 |
| 10:54 | 6. Event service | 01:25 |
| 12:19 | 7. Expense service | 05:08 |
| 17:27 | 8. Treasury service | 03:51 |
| 21:18 | 9. Reporting service | 02:25 |
| 23:43 | 10. Frontend | 03:16 |
| 26:59 | 11. Live demo | 04:01 |
| 31:00 | 12. End to end and testing | 01:49 |

## 0. Introduction

### 00:00–00:24 · Orgwise

*Scene 0.1 · On screen: Title card*

Hi everyone, and welcome to the Orgwise codebase walkthrough. In this video we'll go through the whole system, service by service, and look at the actual code that makes each part work. By the end you should understand how a request travels through the system and why each piece is designed the way it is.

### 00:24–01:01 · What Orgwise does

*Scene 0.2 · On screen: Summary slide*

Orgwise helps a student organization manage its money. The President creates an event and gives it a planned budget. An Associate drafts an expense against that event and submits it. Officers then approve it in stages: first the Finance Head, then the Operations Head, and for large amounts, the President. Once it is fully approved, the Finance Head pays it out of the treasury. Finally, the reporting service pulls all of this together so officers can see how much of each budget is planned, reserved and actually spent.

### 01:01–01:27 · Who built what

*Scene 0.3 · On screen: Table*

The project is split into five domain services, and each team member owns one. Pat owns Identity, plus the Config Server and the shared authentication code. Rain owns Events and the Eureka discovery server. Meg owns Expenses and the internal API contracts. Lui owns Treasury, the MySQL setup and Docker Compose. And Aki owns Reporting, the gateway and the frontend dashboard.

## 1. Architecture

### 01:27–02:05 · System architecture

*Scene 1.1 · On screen: Diagram*

Here is the big picture. Every request from the React app or from Postman goes to one place: the API Gateway on port 8080. The gateway checks the token and routes the request to one of five services: Identity, Event, Expense, Treasury or Reporting. The services find each other through Eureka, the discovery server, and they all load their settings from the Config Server. Some services also call each other. Treasury calls Expense when it pays something, and Reporting reads from Event, Expense and Treasury to build its reports.

### 02:05–02:32 · One database per service

*Scene 1.2 · On screen: `db/init/01-create-schemas.sql:1-9`*

Each service owns its own data. This script runs the first time the MySQL container starts, and creates five separate schemas: identity, event, expense, treasury and reporting. A second script creates a separate database user for each service. That means no service can reach into another service's tables. If Reporting needs expense figures, it has to ask the Expense service through its API.

### 02:32–03:02 · Running the stack with Docker Compose

*Scene 1.3 · On screen: Summary slide*

Docker Compose runs the whole stack. MySQL starts first, then the Config Server and the Eureka discovery server, then the five domain services, and finally the gateway and the frontend. Only the gateway, on port 8080, and the frontend, on port 3000, are meant to be opened by users. Passwords and the shared JWT secret come from a dot env file, so no secrets are written into the code.

## 2. Infrastructure

### 03:02–03:30 · Config Server and Eureka

*Scene 2.1 · On screen: Summary slide*

Two small applications support everything else. The Config Server serves the files in the config-repo folder. The shared application dot yml applies to every service, and each service also has its own file with its database and service-specific settings. Eureka is the discovery server. When a service starts, it registers itself, so the others can call it by name instead of by a hard-coded address.

### 03:30–04:03 · Shared circuit breaker settings

*Scene 2.2 · On screen: `config-repo/application.yml:23-33`*

One important shared setting is the circuit breaker. Whenever one service calls another, Resilience4j watches the last ten calls. If half of them fail, the breaker opens, and further calls fail immediately instead of waiting on a service that is down. After ten seconds it lets three test calls through, and if they succeed, traffic flows normally again. A 4xx answer, like a validation error, does not count as a failure, because the service is still up.

## 3. Shared library

### 04:03–04:33 · JwtUtil.generateToken

*Scene 3.1 · On screen: `orgwise-common/src/main/java/com/fintech/orgwise/common/security/JwtUtil.java:89-106`*

Now the shared library, orgwise-common. Every service uses it for security. JwtUtil creates and reads the login tokens. generateToken checks that a username and a role are present, then builds a token with the username as the subject, the role and the officer ID as claims, and an expiry time. By default a token lasts eight hours. It is signed with HS256 using a secret key that all services share.

### 04:33–05:02 · JwtUtil.parse

*Scene 3.2 · On screen: `orgwise-common/src/main/java/com/fintech/orgwise/common/security/JwtUtil.java:145-156`*

parse does the reverse. It verifies the signature and the expiry date. If someone changed the token or it has expired, this throws an exception. It also rejects any token without a role. If everything checks out, it returns a JwtPrincipal, a small record holding the officer ID, the username and the role. The rest of the code works with that record instead of the raw token.

### 05:02–05:33 · JwtFilter.doFilterInternal

*Scene 3.3 · On screen: `orgwise-common/src/main/java/com/fintech/orgwise/common/security/JwtFilter.java:56-71`*

JwtFilter runs once on every request that reaches a service. It reads the Authorization header, and if it holds a Bearer token, parses it. On success it stores the officer in Spring Security's context with an authority like ROLE underscore FINANCE underscore HEAD. That is what makes annotations like PreAuthorize hasRole work in the controllers. If the token is bad, the filter clears the context and lets Spring Security reject the request.

### 05:33–06:12 · The rest of orgwise-common

*Scene 3.4 · On screen: Summary slide*

The rest of the shared library keeps the services consistent. Roles holds the role names as constants, including a special SERVICE role. CurrentOfficer is a helper for getting the logged-in officer. FeignAuthInterceptor adds a token to every call one service makes to another. During a user's request it forwards that user's own token, so permissions follow the request. For background jobs with no user, it creates a short-lived service token instead. And the base exception handler and response envelopes make sure every service returns success and error responses in the same JSON shape.

## 4. API Gateway

### 06:12–06:38 · RouteConfiguration.publicApiRoutes

*Scene 4.1 · On screen: `api-gateway/src/main/java/com/fintech/orgwise/gateway/config/RouteConfiguration.java:24-41`*

Now the API Gateway, built on Spring Cloud Gateway. RouteConfiguration decides where each request goes. Paths starting with auth, officers or admin officers go to Identity. Events go to the Event service, expenses to Expense, treasury and transfers to Treasury, and reports to Reporting. The lb prefix means the gateway looks the service up in Eureka and load-balances across its instances.

### 06:38–07:10 · JwtAuthenticationFilter.filter (gateway)

*Scene 4.2 · On screen: `api-gateway/src/main/java/com/fintech/orgwise/gateway/filter/JwtAuthenticationFilter.java:62-82`*

The gateway's JWT filter is the first security check. Login and register are public, so they pass straight through. Every other API call must carry exactly one valid Bearer token. If the token is missing, expired or forged, the gateway answers 401 right away, and the request never reaches a service. The gateway only checks that the token is valid. Each service still checks whether that officer's role is allowed to do the specific action.

### 07:10–07:36 · InternalPathBlockFilter

*Scene 4.3 · On screen: `api-gateway/src/main/java/com/fintech/orgwise/gateway/filter/InternalPathBlockFilter.java:17-55`*

Services expose some internal endpoints just for each other, like the one Treasury uses to mark an expense as paid. Those must never be reachable from outside. InternalPathBlockFilter runs before everything else, and if any segment of the path is the word internal, in any letter case, it returns 404. From the outside, those endpoints simply do not exist.

### 07:36–08:06 · Other gateway pieces

*Scene 4.4 · On screen: Summary slide*

A few more gateway pieces. The filters run in a fixed order: first the internal path block, then CORS, then the JWT check. Running the internal block first means even a request with a valid token can't reach an internal endpoint. The CORS configuration lets the frontend call the API from the browser. And the OpenAPI aggregation combines every service's API docs into one Swagger page on the gateway.

## 5. Identity service

### 08:06–08:33 · Role enum

*Scene 5.1 · On screen: `identity-service/src/main/java/com/fintech/orgwise/identity/entity/Role.java:12-48`*

Now the Identity service, which handles accounts and logins. Everything starts with these five roles. Admin manages officer accounts. President owns events and budgets. Finance Head releases money. Operations Head approves event expenses. And Associate is the regular member who drafts and submits expenses. The from method converts text into a role, and accepts values with or without the ROLE underscore prefix.

### 08:33–09:03 · AuthService.register

*Scene 5.2 · On screen: `identity-service/src/main/java/com/fintech/orgwise/identity/service/AuthService.java:64-75`*

register creates a new account. It trims and lowercases the username and email, then rejects them if they are already taken. The password is hashed with the password encoder, so the plain text is never stored. Notice that anyone who registers themselves becomes an Associate. Higher roles can only be given by an Admin. The method then issues a token right away, so the new member is logged in.

### 09:03–09:31 · AuthService.login

*Scene 5.3 · On screen: `identity-service/src/main/java/com/fintech/orgwise/identity/service/AuthService.java:91-106`*

login loads the officer and compares the password against the stored hash. Look at the error message: it is the same, invalid username or password, whether the username doesn't exist or the password is wrong. That way an attacker can't use the login form to find out which usernames exist. Deactivated accounts are refused. On success, issueToken returns the JWT, its lifetime and the officer's details.

### 09:31–10:01 · OfficerService.changeRole and setActive

*Scene 5.4 · On screen: `identity-service/src/main/java/com/fintech/orgwise/identity/service/OfficerService.java:155-201`*

OfficerService is what the Admin page uses. Along with list, which searches and filters officers, and create, the two most interesting methods are changeRole and setActive. Both protect the system from being locked out. An admin cannot remove their own admin role or deactivate themselves, and the last active admin can never be demoted or deactivated. Without those rules, one wrong click could leave nobody able to manage accounts.

### 10:01–10:28 · Creating the first admin

*Scene 5.5 · On screen: `identity-service/src/main/java/com/fintech/orgwise/identity/config/IdentityBootstrapConfiguration.java:57-79`*

There is a chicken-and-egg problem: you need an admin to create officers, but a fresh database has no admin. This bootstrap method solves it. When Identity starts, it checks whether an active admin exists. If not, it creates one from the username and password in the configuration. If an admin already exists, or the password is blank, it skips safely and logs why.

### 10:28–10:54 · Identity endpoints

*Scene 5.6 · On screen: Summary slide*

Here are Identity's endpoints. Register and login are public. Auth me and officers me return the current officer. Everything under admin officers requires the Admin role. And there's one internal endpoint, which the Expense service uses to check that an officer is still active and still has the role in their token. We'll see why that matters in the Expense chapter.

## 6. Event service

### 10:54–11:24 · Event service overview

*Scene 6.1 · On screen: Summary slide*

The Event service stores events and their planned budgets. Each event has a name, description, location, date and planned budget. Any logged-in officer can view events, but only the President or an Admin can create, edit or delete them. EventService has six methods. list, get and getBudget are simple reads, and create saves a new event. The interesting logic is in update and delete, because they depend on the Expense service.

### 11:24–11:49 · EventService.update

*Scene 6.2 · On screen: `event-service/src/main/java/com/fintech/orgwise/event/service/EventService.java:118-139`*

update has one important rule. If the President raises the budget, that is always fine. But if they lower it, the service first asks the Expense service how much money is already reserved by expenses for this event. The new budget cannot go below that amount. Otherwise, the event could end up with more approved expenses than budget.

### 11:49–12:19 · EventService.delete and the Expense fallback

*Scene 6.3 · On screen: `event-service/src/main/java/com/fintech/orgwise/event/service/EventService.java:155-161`, `event-service/src/main/java/com/fintech/orgwise/event/client/ExpenseClientFallbackFactory.java:25-59`*

delete follows the same idea. An event that already has expense requests cannot be deleted. The check is written as not Boolean dot FALSE, so only a definite no from the Expense service allows the delete. And if the Expense service is down, the Feign fallback factory, shown below, throws a Service Unavailable error. So when the service can't be sure, it refuses rather than deleting something it shouldn't.

## 7. Expense service

### 12:19–12:54 · Expense lifecycle

*Scene 7.1 · On screen: Diagram*

The Expense service is the heart of the workflow, so let's look at the lifecycle first. An expense starts as a draft. When submitted, it waits for the Finance Head. A reimbursement only needs the Finance Head. An event expense goes on to the Operations Head. If it is a minor expense, under five thousand pesos, it is then approved. A major expense needs the President as well. Any rejection ends the request. Once approved, Treasury can pay it, and it becomes disbursed.

### 12:54–13:24 · ExpenseService.createDraft

*Scene 7.2 · On screen: `expense-service/src/main/java/com/fintech/orgwise/expense/service/ExpenseService.java:71-79`*

createDraft is where an expense begins. First, requireActive confirms the caller is an active Associate. The requester's ID and username are taken from the token, not from the request body, so nobody can file an expense under someone else's name. Then apply copies the fields in and runs the budget check. updateDraft and deleteDraft work the same way, and both only allow changes while the expense is still a draft.

### 13:24–13:54 · setStages and reserve

*Scene 7.3 · On screen: `expense-service/src/main/java/com/fintech/orgwise/expense/service/ExpenseService.java:282-309`, `expense-service/src/main/java/com/fintech/orgwise/expense/service/ExpenseThreshold.java:35-36`*

Two helpers do the setup. setStages decides which approvals are required. Finance is always required, Operations only for event expenses, and the President only for major ones. ExpenseThreshold dot classify, shown at the bottom, makes that call: below five thousand is minor, five thousand or more is major. reserve checks the budget. It locks the event, subtracts what other expenses have already reserved, and rejects the amount if it doesn't fit.

### 13:54–14:24 · EventBudgetGuard.lock

*Scene 7.4 · On screen: `expense-service/src/main/java/com/fintech/orgwise/expense/service/EventBudgetGuard.java:41-49`*

Why lock? Imagine two Associates submit expenses for the same event at the same moment. Each check might see enough budget left, and together they would overspend. EventBudgetGuard prevents that. It keeps one lock row per event. If the row doesn't exist yet, it creates it in a separate transaction, then locks it with a select for update. Budget checks for the same event now happen one at a time.

### 14:24–14:44 · ExpenseService.submit

*Scene 7.5 · On screen: `expense-service/src/main/java/com/fintech/orgwise/expense/service/ExpenseService.java:130-139`*

submit sends the draft for approval. It only works on drafts, and for event expenses it checks the budget again, because the remaining budget may have changed since the draft was saved. Then it recalculates the approval stages and moves the status to pending finance approval.

### 14:44–15:10 · ExpenseService.decide: the guards

*Scene 7.6 · On screen: `expense-service/src/main/java/com/fintech/orgwise/expense/service/ExpenseService.java:172-181`*

decide handles every approval and rejection. Before anything else, it runs several checks. It locks the expense row so two approvers can't act on it at the same time. It blocks self-approval, so you can never approve your own request. It re-checks the officer's role with Identity. And it refuses to change a request that has already been rejected or paid.

### 15:10–15:40 · ExpenseService.decide: the stages

*Scene 7.7 · On screen: `expense-service/src/main/java/com/fintech/orgwise/expense/service/ExpenseService.java:183-211`*

Then a switch on the caller's role handles their stage. For the Finance Head, a rejection ends the request, a reimbursement becomes approved, and an event expense moves to the Operations Head. For the Operations Head, a major expense goes to the President, and a minor one is approved. The President makes the final call. Each stage records who decided, when, and their comment, which gives a full audit trail.

### 15:40–16:04 · OfficerDirectory.requireActive

*Scene 7.8 · On screen: `expense-service/src/main/java/com/fintech/orgwise/expense/service/OfficerDirectory.java:40-50`*

Why re-check the role? A token is valid for up to eight hours. If an Admin demotes or deactivates someone, their old token would still say Finance Head. requireActive closes that gap. It asks Identity for the officer's current status and role, and blocks them right away if they were deactivated or their role changed.

### 16:04–16:31 · ExpenseQueryService and internal endpoints

*Scene 7.9 · On screen: Summary slide*

ExpenseQueryService handles the read side. search returns a list based on your role, so Associates only see their own requests and approvers see their queue. totals and eventTotals give Reporting the approved and disbursed sums. reserved and existsForEvent answer the Event service. And snapshot gives Treasury the details of an expense before it pays. These sit behind internal endpoints the gateway blocks.

### 16:31–17:00 · DisbursementService.disburse

*Scene 7.10 · On screen: `expense-service/src/main/java/com/fintech/orgwise/expense/service/DisbursementService.java:59-77`*

disburse is called by Treasury when it pays an expense. It is idempotent, meaning that if Treasury retries with the same transfer reference, it just returns the same result instead of paying twice. A reference that was already reverted can never be used again. The expense must be approved, and the amount must exactly match. Then it marks the expense as disbursed and stores the transfer reference.

### 17:00–17:27 · DisbursementService.revert

*Scene 7.11 · On screen: `expense-service/src/main/java/com/fintech/orgwise/expense/service/DisbursementService.java:93-103`*

revert is the undo button. If a payment fails partway through, Treasury calls this. If the expense was disbursed with this reference, it goes back to approved. Either way, the reference is saved as retired. That covers a tricky case: if the original disburse call arrives late, after the revert, it will be rejected instead of marking the expense as paid again.

## 8. Treasury service

### 17:27–18:03 · The disbursement saga

*Scene 8.1 · On screen: Diagram*

Paying an expense touches two services, each with its own database, so we can't use one database transaction. Instead, Treasury runs a saga, which is a series of local steps with an undo step if something fails. Step one: reserve the funds and record a pending transfer. Step two: ask Expense to mark the expense as disbursed. If that works, step three marks the transfer as completed. If it fails, Treasury compensates: it reverts the expense, refunds the balance, and marks the transfer as failed.

### 18:03–18:34 · DisbursementSaga.disburse

*Scene 8.2 · On screen: `treasury-service/src/main/java/com/fintech/orgwise/treasury/service/DisbursementSaga.java:76-101`*

Here is the saga in code. Only the Finance Head may pay. It fetches the expense snapshot from Expense, then calls reserveFunds, which is step one. Then it calls markDisbursed on the Expense service, which is step two. If that throws any exception, compensate runs. Otherwise completeTransfer finishes step three. Notice that the remote call happens between two separate local transactions, so the treasury account is never locked while waiting on the network.

### 18:34–19:02 · TransferService.reserveFunds

*Scene 8.3 · On screen: `treasury-service/src/main/java/com/fintech/orgwise/treasury/service/TransferService.java:96-122`*

reserveFunds is step one. It checks the expense is approved and has a positive amount. It locks the treasury account row, so two payments can't change the balance at the same time. It makes sure there is no pending or completed transfer for this expense already, which prevents double payment. Then it debits the balance and saves a new transfer record, which starts as pending.

### 19:02–19:31 · DisbursementSaga.compensate

*Scene 8.4 · On screen: `treasury-service/src/main/java/com/fintech/orgwise/treasury/service/DisbursementSaga.java:118-132`*

compensate is the undo path. First it tries to revert the expense on the Expense service. That's best effort, since Expense might be the thing that's down. Then compensateTransfer refunds the balance and marks the transfer as failed. If Expense rejected the request, the Finance Head gets a 409 conflict. If Expense couldn't be reached, they get a 503. Either way, the message says the balance was restored.

### 19:31–19:55 · completeTransfer and compensateTransfer

*Scene 8.5 · On screen: `treasury-service/src/main/java/com/fintech/orgwise/treasury/service/TransferService.java:137-174`*

These two methods end the saga, and they guard against each other. A failed transfer can never be completed, and a completed transfer can never be refunded. compensateTransfer locks the account, credits the amount back, and marks the transfer as failed. If it's called twice, the second call does nothing, so retries are safe.

### 19:55–20:25 · PendingTransferReconciler

*Scene 8.6 · On screen: `treasury-service/src/main/java/com/fintech/orgwise/treasury/service/PendingTransferReconciler.java:76-111`*

What if Treasury crashes in the middle of a saga? A transfer could stay pending forever. The reconciler fixes that. Every minute it looks for pending transfers that are too old. For each one, it asks Expense what really happened. If Expense says the expense was disbursed with this reference, the transfer is completed. Otherwise it is refunded. It also retries any expense reverts that couldn't be confirmed earlier.

### 20:25–20:48 · TransferService.getTransfer

*Scene 8.7 · On screen: `treasury-service/src/main/java/com/fintech/orgwise/treasury/service/TransferService.java:263-271`*

The read side of Treasury also checks permissions. getTransfer lets the Finance Head, President and Admin view any transfer. Anyone else can only see a transfer if they were the one who got paid, which is checked against the officer ID in their token. That powers the personal transfer history page for Associates.

### 20:48–21:18 · Treasury endpoints and queries

*Scene 8.8 · On screen: Summary slide*

To finish Treasury, here are its endpoints. The disbursable queue lists approved expenses, minus any that are already being paid. Posting to transfers runs the saga. There are ledger views for officers and a personal view for members. The aggregate endpoint gives Reporting the balance and the total paid per event. On first start, a bootstrap creates the main treasury account with an opening balance of one hundred thousand pesos.

## 9. Reporting service

### 21:18–21:48 · How a report is built

*Scene 9.1 · On screen: Diagram*

The Reporting service doesn't own any financial data. It reads it. For a report, it gets the events and budgets from Event, the approved but unpaid amounts from Expense, and the balance and payments from Treasury. It combines them by event ID. Every complete report is saved as a snapshot in its own database. If a source goes down, it serves the last saved snapshot, clearly marked as stale.

### 21:48–22:21 · ReportService.getSummary

*Scene 9.2 · On screen: `reporting-service/src/main/java/com/fintech/orgwise/reporting/service/ReportService.java:69-95`*

getSummary builds the organization-wide report. It loads all events, the expense totals and the treasury totals, then builds one row per event with planned, reserved and disbursed amounts. If everything succeeds, it saves a snapshot and returns the fresh report. If any source is unavailable, the catch block loads the latest snapshot and marks it as stale. If there's no snapshot yet, the original 503 error is returned. getEventReport works the same way for a single event.

### 22:21–22:50 · Validating upstream data

*Scene 9.3 · On screen: `reporting-service/src/main/java/com/fintech/orgwise/reporting/service/ReportService.java:219-238`, `reporting-service/src/main/java/com/fintech/orgwise/reporting/service/ReportService.java:316-318`*

Reporting is also strict about the data it receives. Reserved money is approved minus disbursed, and that can never be negative. Amounts must exist and can't be below zero, and the currency must be a three-letter code. If anything looks wrong or incomplete, requireComplete throws a Service Unavailable error. That way the service falls back to the last good snapshot instead of showing a report with wrong numbers.

### 22:50–23:14 · SnapshotService

*Scene 9.4 · On screen: `reporting-service/src/main/java/com/fintech/orgwise/reporting/service/SnapshotService.java:14-61`*

SnapshotService has just two methods. save turns the whole report into JSON and stores it with its type, event ID and generation time. latest finds the newest snapshot for that report and turns it back into an object. The snapshots live in Reporting's own schema, so it never needs access to another service's database.

### 23:14–23:43 · Feign fallback in Reporting

*Scene 9.5 · On screen: `reporting-service/src/main/java/com/fintech/orgwise/reporting/client/ExpenseClientFallbackFactory.java:10-54`*

Each client in Reporting has a fallback factory like this one. When a call to Expense fails, or the circuit breaker is open, the fallback runs. UpstreamFailure dot translate decides what kind of failure it was. A real outage becomes a Service Unavailable error, which triggers the snapshot fallback we just saw. A 4xx stays a client error. The Event and Treasury clients follow the same pattern.

## 10. Frontend

### 23:43–24:11 · Frontend stack

*Scene 10.1 · On screen: Summary slide*

Now the frontend. It's a React 18 app written in TypeScript and built with Vite. React Router handles pages, and TanStack Query fetches and caches data from the API. Each backend service has its own API module in the source api folder. Styling uses Tailwind, and tests run with Vitest. In production, nginx serves the built files and forwards API calls to the gateway.

### 24:11–24:41 · api/client.ts

*Scene 10.2 · On screen: `frontend/src/api/client.ts:24-62`*

client dot ts is the single Axios instance every API module uses. A request interceptor reads the token from local storage and adds it as a Bearer header. A response interceptor watches for 401 responses. If the token expired, it removes it and fires an unauthorized event, which the auth context listens for to log the user out. Login and register are excluded, since a 401 there just means wrong credentials.

### 24:41–25:09 · ProtectedRoute

*Scene 10.3 · On screen: `frontend/src/auth/ProtectedRoute.tsx:24-45`*

ProtectedRoute wraps every private page. While the session is being checked, it shows a short message. If you're not logged in, it redirects to the login page and remembers where you were going. If the page needs certain roles and yours isn't one of them, you see an access denied message. This is just for a better experience. The backend still enforces every permission.

### 25:09–25:38 · Routes by role (App.tsx)

*Scene 10.4 · On screen: `frontend/src/App.tsx:127-157`*

In App dot tsx, each route lists which roles can open it, and these match the backend rules. Everyone can view events, but only the President and Admin can create or edit them. My Expenses is for Associates. The approval queue is for the three approver roles. Treasury and Reports are for the Finance Head, President and Admin. And every officer can see their own transfer history.

### 25:38–26:07 · Page tour

*Scene 10.5 · On screen: Summary slide*

Here's a quick tour of the pages. Login and register get you a token. The events pages list and edit events. The expense pages let an Associate draft, submit and track a request. The approval queue lets approvers approve or reject with a comment. The treasury pages handle payment and transfer history. The reports dashboard shows the financial summary. And officer management gives Admins their account tools.

### 26:07–26:35 · TreasuryPage: the disburse mutation

*Scene 10.6 · On screen: `frontend/src/pages/treasury/TreasuryPage.tsx:52-61`*

Here's how the Treasury page pays an expense. The disburse mutation calls the disburse function, which posts to the transfers endpoint. On success it shows the new transfer, and on error a readable message. In both cases it refreshes the treasury data. That matters, because even a failed payment adds a failed row to the ledger, and the balance should show it was restored.

### 26:35–26:59 · StaleBanner

*Scene 10.7 · On screen: `frontend/src/components/StaleBanner.tsx:13-28`*

Finally, StaleBanner. This is where the reporting fallback becomes visible to the user. If the report is fresh, it shows nothing. If Reporting returned a saved snapshot, the dashboard shows this amber banner saying a source is unavailable, along with the exact time those figures were generated. Users always know whether they're looking at live numbers.

## 11. Live demo

### 26:59–27:20 · a new member registers

*Live demo · On screen: live recording of the running app*

Now let's see the app actually running. These are all the services running locally with a fresh database. First, a new member creates an account. As we saw in the register method, anyone who signs up this way becomes an Associate. They're logged in right away.

### 27:20–27:40 · the Admin manages officers

*Live demo · On screen: live recording of the running app*

Next, the Admin signs in. On the officer management page, the Admin can see every account, search and filter them, change roles and deactivate accounts. The other officers for this demo, the President, Finance Head and Operations Head, were set up beforehand through the Admin API.

### 27:40–28:02 · the President creates an event

*Live demo · On screen: live recording of the running app*

The President signs in and creates an event with a planned budget of twenty thousand pesos. This is the spending cap that every expense for this event is checked against.

### 28:02–28:33 · the Associate files expenses

*Live demo · On screen: live recording of the running app*

The Associate signs in and files an expense against that event: seven thousand five hundred pesos for catering. That is five thousand or more, so it is a major expense and will need all three approvals. After saving the draft, the Associate submits it. A second, smaller expense is also filed, which we'll use later.

### 28:33–28:56 · stage 1, Finance Head approval

*Live demo · On screen: live recording of the running app*

The Finance Head opens the approval queue and sees both requests waiting. They approve each one. This is the first stage in the decide method, and both now move on to the Operations Head.

### 28:56–29:18 · stage 2, Operations Head approval

*Live demo · On screen: live recording of the running app*

The Operations Head approves next. The small printing expense is minor, so it becomes fully approved here. The catering expense is major, so it goes on to the President.

### 29:18–29:35 · stage 3, President approval

*Live demo · On screen: live recording of the running app*

The President's queue only has the major catering expense. After this approval, it is fully approved and ready to be paid.

### 29:35–29:58 · the Finance Head pays from treasury

*Live demo · On screen: live recording of the running app*

The Finance Head opens the Treasury page. The balance starts at one hundred thousand pesos, and both approved expenses are in the queue. Paying the catering expense runs the disbursement saga. The balance drops by seven thousand five hundred, and the transfer appears in the ledger as completed.

### 29:58–30:17 · the finance report

*Live demo · On screen: live recording of the running app*

On the Reports dashboard, the same payment shows up. The report combines data from three services: the event budget, the catering amount as disbursed, and the unpaid printing expense as reserved. A snapshot of this report has now been saved.

### 30:17–30:43 · Expense service goes down

*Live demo · On screen: live recording of the running app*

Now for resilience. We've just stopped the Expense service. When the Finance Head refreshes the report, the dashboard still works. It shows the last saved snapshot, with a banner that says when those figures were generated. On the Treasury page, the approved queue can't be loaded, so no payment can be made, and the balance stays the same.

### 30:43–31:00 · the member's transfer history

*Live demo · On screen: live recording of the running app*

Finally, the Associate signs in and checks their own transfer history. They see the payment made to them, and only transfers paid to them. That completes the full journey, from registration to payment and reporting.

## 12. End to end and testing

### 31:00–31:34 · One expense, end to end

*Scene 12.1 · On screen: Diagram*

Let's put it all together with one expense. The President creates an event with a budget. An Associate drafts an expense, and the budget guard reserves room for it. The Finance Head, Operations Head and, if it's major, the President approve it. The Finance Head pays it through the saga, which debits the treasury and marks the expense disbursed. And the report now shows the money as disbursed for that event. Every step goes through the gateway with a token.

### 31:34–32:03 · How the code is tested

*Scene 12.2 · On screen: Summary slide*

The code is tested at several levels. Unit tests cover services and entities, with their dependencies mocked. Web slice tests check each controller's security rules and JSON responses. Repository tests check queries and locks. WireMock tests run the Feign clients against fake services, including failures. Integration tests run whole workflows, like the full expense approval. On the frontend, Vitest covers the API modules, auth and every page.

### 32:03–32:34 · Verification results

*Scene 12.3 · On screen: Test results*

And here are the results from the last full verification, on November 29. All six hundred sixty-eight backend tests passed, and the frontend passed one hundred sixty-three tests and built for production. The Postman collection checked the gateway and a real payment with twenty-eight assertions. Six more assertions covered an Expense outage, confirming that the report falls back to the saved snapshot, payment returns 503, and the treasury balance does not change.

### 32:34–32:49 · Thank you

*Scene 12.4 · On screen: Title card*

That's the Orgwise codebase: five services, each owning its own data, connected through a gateway, with sagas, circuit breakers and snapshots keeping the money correct even when something goes down. Thanks for watching.
