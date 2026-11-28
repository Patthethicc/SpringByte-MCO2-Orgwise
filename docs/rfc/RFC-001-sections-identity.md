# RFC-001: Identity & Access sections (draft for merge)

**Author:** Pat · **Status:** Ready for merge into `RFC-001-orgwise-decomposition.md` (Rain, editor)

This file holds Pat's two parts of RFC-001: the **context #1 rationale** (§3) and
**§6 Security**. Everything described here is implemented and tested in `identity-service/`,
`orgwise-common/` and `config-server/`; test IDs (e.g. `IT-02`, `JT-07`) refer to
`docs/test-cases/identity-service-test-cases.md` and `docs/test-cases/orgwise-common-test-cases.md`.

---

## §3, context #1: Identity & Access → `identity-service`

**Aggregate owned:** `Officer` (credentials, profile, `Role`, active flag). Schema
`orgwise_identity`, reachable only by the `identity_user` MySQL account.

**Why it is its own service.**

1. **It is the security boundary.** Identity is the only context that stores password hashes and
   the only component that mints JWTs. Keeping that code and those hashes in one small service means
   a bug in expense approval or reporting cannot read credentials or sign a token. Every other
   service only ever sees a signed claim (`sub`, `role`, `officerId`) — never a password, never a
   hash.
2. **One issuer, one source of truth for roles.** If several services could mint tokens, a
   compromised service could grant itself `ADMIN`. With a single issuer and a shared verification
   key, the trust decision is made in exactly one place (RFC §6).
3. **It is a generic supporting subdomain.** Login, registration and role management are not part of
   Orgwise's differentiating domain (events, approvals, money). They are commodity security
   plumbing that changes for security reasons, on a different schedule from the business services.
   Isolating it lets us harden and redeploy identity without touching the domain logic.
4. **Different data and failure profile.** Identity has a tiny schema, read-mostly traffic and a
   hard availability requirement at sign-in time. It has no reason to share a connection pool or a
   release cycle with reporting's heavy aggregations or treasury's money-moving transactions.
5. **It keeps the monolith's `User` table out of every other context.** In MCO1, `User` and
   `AccountSecurity` were reachable from unrelated services. Here the only cross-context officer
   data is the `OfficerDTO` snapshot returned by the internal API (`id`, `username`, `fullName`,
   `email`, `role`, `active`, timestamps) — no credentials.

**Why it is not merged with a neighbour.**

* *Not with expense/treasury:* that would put password hashes and token signing in the same process
  and schema as the approval workflow and the ledger. It would also re-create the monolith's shared
  `User` table and let any change to approval policy force a redeploy of authentication.
* *Not split further (separate "Credentials" and "Directory" services):* the `Officer` aggregate is
  small and its invariants are local — a username/email is unique, a password is a BCrypt hash, a
  role is one of five values, and at least one active admin must remain. Splitting them would put a
  network call inside every login and create two sources of truth for the same row. The
  last-admin/self-demotion rules (OS-13 – OS-18) need one transaction over the officer table.

**Ubiquitous language inside this context:** *officer* (one account), *role* (`ADMIN`,
`FINANCE_HEAD`, `OPERATIONS_HEAD`, `ASSOCIATE`, plus the internal `SERVICE` role), *activation*
(whether the account may sign in), *bootstrap admin* (the first ADMIN created only when none
exists), *user token* (8 h, has `officerId`) and *service token* (5 min, `SERVICE`, no
`officerId`). To every other context an officer is only a *requester*, *approver*, *recipient* or
*disburser* identified by ID and a name snapshot.

---

## §6 Security

### 6.1 Trust model in one picture

```
Browser ──HTTPS──► API Gateway ──lb://──► domain service ──Feign──► internal API
   │                 │ 1. verify JWT          │ 2. verify JWT again      │ 3. verify JWT again
   │                 │ 2. block /internal/**  │ 3. @PreAuthorize +       │    (defense in depth)
   │                 │ 3. CORS                │    service-layer rules   │
   └── Authorization: Bearer <JWT> ───────────┴──────────────────────────┘
```

The gateway is the **edge** control: it validates the token, applies CORS and refuses any request
whose path contains `/internal/`. It is *not* the only control. Every service re-validates the same
token with the shared `JwtFilter` (JF-01 – JF-05), because a request can also arrive from another
service inside the Docker network. The frontend hides links by role, but it is a convenience, not a
security boundary: the controller and the service layer re-check every rule.

### 6.2 Token format and claims

| Property | Value | Why |
|---|---|---|
| Algorithm | HS256 | One shared secret is enough for a course-sized system; verification is cheap and stateless. RS256 with a JWKS endpoint is the production upgrade path. |
| Claims | `sub` (username), `role` (name without `ROLE_`), `officerId`, `iat`, `exp` | Every service needs *who* and *what role*; `officerId` lets treasury/reporting key rows without a lookup. |
| User-token lifetime | `jwt.ttl`, default **PT8H** | A full working day without forcing a re-login. Configurable per environment through the Config Server. |
| Service-token lifetime | `jwt.service-ttl`, default **PT5M** | Used only when background work has no user request to forward (FI-02, FI-03). Short enough that a leaked token ages out quickly. |
| Signing key | Base64 HS256 secret, **≥ 256 bits decoded**, `jwt.secret` | `JwtUtil` refuses a short key at start-up (JT-13). Compose injects `JWT_SECRET`; the committed value is a development-only default. |

Identity signs; every other service only parses. A token is accepted only if the signature, the
`exp` claim and the mandatory `role` claim are valid (JT-05 – JT-08). A malformed or missing
`officerId` becomes `null` rather than failing the request (JT-04), so an older token cannot take a
service down.

### 6.3 Authentication rules

* **Passwords** are stored as BCrypt hashes with the default strength (matching MCO1) and never
  leave identity-service: `OfficerDTO` has no password field (OF-01, AS-01).
* **Login** returns the same `401 Invalid username or password` for an unknown username and a wrong
  password (AS-05, AS-06), so the endpoint cannot be used to enumerate accounts. A deactivated
  account gets `401 This account has been deactivated` only after the correct password is supplied
  (AS-07, IT-05).
* **Registration** is public and always creates an `ASSOCIATE` (AS-01, IT-04). There is no way for a
  caller to choose `ADMIN` through the public endpoint; only an existing admin can create or promote
  an officer (AOC-06, AOC-08).
* **The first admin** is created by a start-up bootstrap only when the table has no active ADMIN. It
  never overwrites an existing username and refuses a blank password (IB-01 – IB-06). The default
  password is for local development; operators must change it and supply `IDENTITY_ADMIN_PASSWORD`
  in any shared environment.

### 6.4 Authorization rules

| Rule | Enforced at | Test |
|---|---|---|
| `ADMIN` only for the whole `/admin/officers/**` tree | `@PreAuthorize("hasRole('ADMIN')")` on the controller | AOC-02, AOC-03 |
| Any signed-in officer for `/auth/me`, `/officers/me` and internal snapshots | filter chain `anyRequest().authenticated()` | AC-06, AC-07, OC-01, IC-03 |
| Login, registration, health and OpenAPI docs are public | explicit `permitAll` matchers | AC-01, AC-04, CS-03 |
| An admin cannot demote themselves | `OfficerService.changeRole` | OS-13 |
| An admin cannot deactivate themselves | `OfficerService.setActive` | OS-17 |
| The last active admin cannot be demoted or deactivated | `OfficerService` count check, inside the same transaction | OS-14, OS-18 |
| Only identity signs tokens; other services only verify | module boundary + shared `JwtUtil` usage | JT-08, IT-02 |

The last two rules are deliberately checked **again in the service layer**, not only in the
controller: the controller knows *who* is calling, but only the service can count the remaining
active admins atomically. Both checks throw `BusinessRuleException`, which the shared handler maps
to **409** (GE-02). The SPA shows the message verbatim (FE-AUTH-43), but a crafted request gets the
same answer.

### 6.5 Service-to-service calls

* **Forward the user's token.** `FeignAuthInterceptor` copies the caller's `Authorization` header
  onto every outgoing Feign request (FI-01), so expense-service can ask identity "who is this?" and
  the downstream service sees the same officer. This keeps the audit trail intact without a second
  authentication scheme.
* **Fall back to a service token.** Background jobs and scheduled reconcilers have no incoming
  request, so the interceptor mints a 5-minute `SERVICE` token with no `officerId` (FI-02, FI-03).
  It never overwrites an explicitly set header (FI-04).
* **Same thread.** Circuit breakers must run on the calling thread
  (`spring.cloud.circuitbreaker.resilience4j.disable-thread-pool: true`), otherwise the request
  context — and therefore the caller's token — is invisible to the interceptor.
* **Internal endpoints are not public.** The gateway blocks `/api/v1/internal/**`; inside the
  network they still require a valid token (IC-03). They return a raw `OfficerDTO`, not the public
  `ApiResponseDTO` envelope (IC-01, IC-02), because they are a service contract rather than a UI
  contract.

### 6.6 Failure behaviour

| Situation | Response | Body |
|---|---|---|
| Missing/invalid/expired token | **401** | shared JSON error from `CustomAuthenticationEntryPoint` (SH-01) |
| Valid token, insufficient role | **403** | shared JSON error from `CustomAccessDeniedHandler` (SH-02) |
| Bean validation failure | **400** | `details` map keyed by field (GE-05, AC-02) |
| Unknown username, email already used, last admin, self-demotion | **409** | the business message (GE-02, OS-10 – OS-18) |
| Missing officer | **404** | the resource message (GE-01, IC-04) |
| Dependency outage (Feign) | **503**, fail closed | `ServiceUnavailableException` (GE-03) |
| Unexpected bug | **500** | generic message; details stay in the log (GE-12) |

No handler returns a stack trace or SQL text (GE-04, GE-12). `JwtFilter` logs only the rejection
reason at DEBUG, never the token itself.

### 6.7 Accepted trade-offs

* **Role changes and deactivation are not instantly reflected in already-issued tokens.** The JWT
  carries a role snapshot, so a promoted officer sees the new role after the next login, and a
  deactivated officer's current token remains valid until `exp`. This is the cost of stateless
  verification. Mitigations: the TTL is configurable (drop it for sensitive environments), the
  gateway can be extended with a revocation check, and rotating `JWT_SECRET` invalidates every token
  at once. For MCO2 the 8-hour window is accepted and documented rather than hidden.
* **The SPA stores the JWT in `localStorage`.** That keeps refresh simple but means an XSS bug could
  read the token. React escapes rendered data, the API never renders HTML, and the token is
  short-lived relative to a session; an httpOnly cookie with CSRF protection is the production
  upgrade. Because the API uses an `Authorization` header (not a cookie), CSRF is not applicable and
  CSRF protection is disabled.
* **HS256 shares one secret with every service.** Any service that can verify can also mint. The
  alternative (RS256 + JWKS) removes that, but adds key distribution and rotation work that is out
  of scope for this iteration. The secret is injected through the Config Server / environment, not
  baked into an image.
* **The internal API trusts the network plus a valid token.** It does not require `ADMIN`, because
  expense-service must be able to resolve an ordinary requester. It exposes only officer snapshots,
  never credentials, and is unreachable through the gateway.
