# Handoff: identity-service, Config Server and orgwise-common (Pat)

Branch: current working tree (uncommitted) · Status: **done, tested, ready to merge**

This note lists what Pat's branch provides, the exact contract other modules can rely on, and the
assumptions each teammate should check. Everything described here passes
`./mvnw verify` from the repository root and `npm test` in `frontend/`.

## 1. What is in this branch

| Area | Files |
|---|---|
| Identity service | `identity-service/**`: `Officer` + `Role`, repository, DTOs, `AuthService`, `OfficerService`, `CustomUserDetailsService`, `SecurityConfig`, admin bootstrap, `AuthController`, `OfficerController`, `AdminOfficerController`, `InternalOfficerController`, exception advice, OpenAPI config, 77 tests |
| Shared library | `orgwise-common/**`: `JwtUtil`, `JwtFilter`, `JwtPrincipal`, `CurrentOfficer`, `Roles`, JSON 401/403 handlers, `FeignAuthInterceptor`, `ApiResponseDTO`, `PageResponseDTO`, `ErrorResponseDTO`, `GlobalExceptionHandler`, shared exceptions, 50 tests |
| Config | `config-server/**` (native profile, 3 tests), `config-repo/application.yml`, `config-repo/identity-service.yml` |
| Build | `orgwise-common`, `config-server` and `identity-service` added to the root reactor (before `treasury-service`) |
| Frontend | `frontend/` Vite + React + TypeScript + Tailwind + Vitest setup, shared `api/client.ts`, `api/authApi.ts`, `api/officerApi.ts`, `auth/AuthContext.tsx`, `auth/ProtectedRoute.tsx`, `components/Layout.tsx`, `components/NavBar.tsx`, `pages/auth/{LoginPage,RegisterPage}.tsx`, `pages/admin/OfficerManagementPage.tsx`, `App.tsx`, `main.tsx`, 46 tests |
| Docs | `docs/test-cases/identity-service-test-cases.md`, `docs/test-cases/orgwise-common-test-cases.md`, `docs/rfc/RFC-001-sections-identity.md` (context #1 + §6), this file |

Verification results:

```text
./mvnw verify
  orgwise-common   50 tests  100.0% lines / 87.1% branches   coverage gate met
  config-server     3 tests  entry point excluded            coverage gate met
  identity-service 77 tests   97.9% lines / 83.0% branches   coverage gate met
  treasury-service 182 tests (unchanged)                     coverage gate met

cd frontend && npm test
  9 test files passed, 8 placeholder files skipped
  83 tests passed (46 Pat + 37 Lui)
npm run typecheck -> clean
npm run build     -> clean
```

## 2. Contract other services can rely on

### 2.1 `orgwise-common` dependency

```xml
<dependency>
    <groupId>com.fintech.orgwise</groupId>
    <artifactId>orgwise-common</artifactId>
    <version>0.0.1-SNAPSHOT</version>
</dependency>
```

Then make the shared beans visible. Identity does:

```java
@SpringBootApplication(scanBasePackages = {
        "com.fintech.orgwise.identity",
        "com.fintech.orgwise.common"
})
```

Use the same pattern with your own package. If you prefer explicit imports, import
`com.fintech.orgwise.common.security.JwtFilter`, the two handlers and your own exception advice;
the component scan is simply the shortest path.

What you get:

| Class | Use |
|---|---|
| `JwtUtil` | `parse(token)` → `JwtPrincipal`; `generateServiceToken(serviceName)` for background Feign calls. Never mint user tokens outside identity. |
| `JwtFilter` | `@Component` `OncePerRequestFilter`; re-validates the bearer token and fills the security context. Disable its plain servlet registration with a `FilterRegistrationBean` (`setEnabled(false)`) exactly as `identity-service/.../SecurityConfig` does, otherwise it runs twice / too early. |
| `JwtPrincipal` | `(officerId, username, role)`; `hasAnyRole("ADMIN", "ROLE_ADMIN")` is case-insensitive and accepts the prefix. |
| `CurrentOfficer.get()` | the principal of the current request; throws when anonymous. |
| `CustomAuthenticationEntryPoint` / `CustomAccessDeniedHandler` | JSON 401 / 403 bodies. |
| `FeignAuthInterceptor` | forwards the caller's token, or mints a 5-minute `SERVICE` token when there is no request. Active only when Feign is on the classpath. |
| `ApiResponseDTO`, `PageResponseDTO`, `ErrorResponseDTO` | the standard envelopes. |
| `GlobalExceptionHandler` | **extend it** in a `@RestControllerAdvice` subclass; do not annotate the base class. |
| `ResourceNotFoundException`, `BusinessRuleException`, `ServiceUnavailableException` | map to 404, 409 and 503. |

`orgwise-common` is a plain library JAR (no Boot repackage, no `main`). It pulls in web MVC,
security, validation, `spring-data-commons`, `spring-tx`, JJWT and an **optional** OpenFeign
starter. If you use Feign, add your own `spring-cloud-starter-openfeign` dependency and put
`@EnableFeignClients` on a separate `@Configuration` class, not on the application class (otherwise
every `@WebMvcTest` tries to build your clients).

### 2.2 Identity HTTP API

All paths below include the gateway prefix `/api/v1`. The public endpoints return the standard
envelope:

```json
{ "success": true, "message": "...", "data": { }, "timestamp": "2026-11-29T..." }
```

| Method | Path | Access | Body / query | Success |
|---|---|---|---|---|
| POST | `/api/v1/auth/login` | public | `{"username":"admin","password":"Admin@12345"}` | 200 `{token, tokenType:"Bearer", expiresInSeconds, officer}` |
| POST | `/api/v1/auth/register` | public | `{username, password, fullName, email}` | 201, same payload; role is always `ASSOCIATE` |
| GET | `/api/v1/auth/me` | any token | — | 200 `OfficerDTO` |
| GET | `/api/v1/officers/me` | any token | — | 200 `OfficerDTO` |
| GET | `/api/v1/admin/officers` | ADMIN | `search, role, active, page, size` (default 20) | 200 `PageResponseDTO<OfficerDTO>` |
| GET | `/api/v1/admin/officers/{id}` | ADMIN | — | 200 `OfficerDTO` |
| POST | `/api/v1/admin/officers` | ADMIN | `{username, password, fullName, email, role}` | 201 `OfficerDTO` |
| PATCH | `/api/v1/admin/officers/{id}/role` | ADMIN | `{"role":"FINANCE_HEAD"}` | 200 `OfficerDTO`; 409 on self-demotion/last admin |
| PATCH | `/api/v1/admin/officers/{id}/status` | ADMIN | `{"active":false}` | 200 `OfficerDTO`; 409 on self-deactivation/last admin |

`OfficerDTO`:

```json
{
  "id": 7,
  "username": "ana",
  "fullName": "Ana Reyes",
  "email": "ana@example.com",
  "role": "ASSOCIATE",
  "active": true,
  "createdAt": "2026-11-01T00:00:00Z",
  "updatedAt": "2026-11-01T00:00:00Z"
}
```

`PageResponseDTO`:

```json
{ "content": [ ], "page": 0, "size": 20, "totalElements": 1, "totalPages": 1 }
```

### 2.3 Internal API (for Feign callers)

| Method | Path | Response |
|---|---|---|
| GET | `/api/v1/internal/officers/{username}` | **raw** `OfficerDTO` (no envelope) |
| GET | `/api/v1/internal/officers/by-id/{id}` | **raw** `OfficerDTO` (no envelope) |

* The gateway must block `/api/v1/internal/**` from outside.
* Inside the network a valid token is still required (user token or `SERVICE` token). There is no
  role restriction, because expense-service must resolve ordinary requesters.
* Unknown officer → 404 with the shared error body.
* These are service contracts, not UI contracts; keep them raw so Feign can decode `OfficerDTO`
  directly, matching the treasury internal style.

Suggested Feign interface:

```java
@FeignClient(name = "identity-service", path = "/api/v1/internal/officers")
public interface OfficerClient {
    @GetMapping("/{username}")
    OfficerDTO byUsername(@PathVariable String username);

    @GetMapping("/by-id/{id}")
    OfficerDTO byId(@PathVariable Long id);
}
```

The fallback should use the name already present in the JWT (as the plan says for
expense → identity), not invented data.

## 3. Configuration contract

### 3.1 Served by the Config Server

`config-repo/application.yml` (every service):

| Key | Default | Notes |
|---|---|---|
| `jwt.secret` | dev-only Base64 value | Must decode to ≥ 256 bits. Compose injects `JWT_SECRET`; **change it outside local dev**. |
| `jwt.ttl` | `PT8H` | user-token lifetime |
| `jwt.service-ttl` | `PT5M` | service-token lifetime |
| `eureka.client.service-url.defaultZone` | `http://localhost:8761/eureka/` | overridden by `EUREKA_URL` in Compose |
| `eureka.instance.prefer-ip-address` | `true` | Compose networking |
| `resilience4j.*` | shared defaults | circuit-breaker window, failure rate, timeouts |

`config-repo/identity-service.yml` (identity only):

| Key | Default |
|---|---|
| `spring.datasource.url` | `jdbc:mysql://${DB_HOST:localhost}:${DB_PORT:3306}/${IDENTITY_DB_NAME:orgwise_identity}...` |
| `spring.datasource.username` / `password` | `${IDENTITY_DB_USER:identity_user}` / `${IDENTITY_DB_PASSWORD:identity_pass}` |
| `spring.jpa.hibernate.ddl-auto` | `update` |
| `orgwise.identity.bootstrap.enabled` | `${IDENTITY_BOOTSTRAP_ENABLED:true}` |
| `orgwise.identity.bootstrap.username` | `${IDENTITY_ADMIN_USERNAME:admin}` |
| `orgwise.identity.bootstrap.password` | `${IDENTITY_ADMIN_PASSWORD:Admin@12345}` |
| `orgwise.identity.bootstrap.full-name` | `${IDENTITY_ADMIN_FULL_NAME:System Administrator}` |
| `orgwise.identity.bootstrap.email` | `${IDENTITY_ADMIN_EMAIL:admin@orgwise.local}` |

The Config Server runs the **native** profile: `config-repo/` is read from disk (mounted at
`/config-repo` in Docker, found as `./config-repo` locally). It serves `/application/default`,
`/identity-service/default` and `/actuator/health`.

### 3.2 Local fallbacks

`identity-service/src/main/resources/application.yml` repeats the same defaults, so the service
starts even when the Config Server is down (`optional:configserver:...`). Port **8081**.

### 3.3 Frontend

| Variable | Default | Notes |
|---|---|---|
| `VITE_API_BASE_URL` | `/api/v1` | Point at the gateway in production; the dev server proxies `/api` to `http://localhost:8080`. |

## 4. What I need from each teammate

### Aki (gateway + frontend shell)

1. **Gateway:** validate the JWT and reject any path containing `/internal/`; forward
   `Authorization` unchanged; allow the SPA origin. Identity itself re-validates, so the gateway is
   the edge check, not the only one.
2. **Routes:** keep `/login`, `/register`, `/admin/officers`, `/treasury` and `/transfers/me`.
   `App.tsx` currently owns the route table because the shell was empty; replace `Layout`/`NavBar`
   with the real shell but keep those paths and the `ProtectedRoute` wrapper.
3. **Auth plumbing:** `AuthProvider` must wrap the router (it validates a stored token with
   `/auth/me`). The shared Axios client is the default export of `src/api/client.ts`; treasury's
   `treasuryApi.ts` already uses it.
4. **Placeholders:** eight test files are `describe.todo(...)` so `npm test` stays green until the
   owning member writes them: `components/DataTable`, `components/StaleBanner`,
   `pages/ApprovalQueuePage`, `pages/EventFormPage`, `pages/EventsPage`, `pages/ExpenseFormPage`,
   `pages/MyExpensesPage`, `pages/ReportsDashboardPage`. Replace them with real tests, do not delete
   the files silently.

### Lui (Docker/Compose/MySQL)

1. Compose already sets `CONFIG_SERVER_URL`, `SPRING_CONFIG_IMPORT`, `EUREKA_URL`, `DB_*`,
   `JWT_SECRET`; identity reads `IDENTITY_DB_USER` / `IDENTITY_DB_PASSWORD` and the
   `IDENTITY_ADMIN_*` overrides. The `orgwise_identity` schema and `identity_user` already exist in
   `db/init`.
2. Mount `config-repo/` read-only at `/config-repo` for the config-server image; the native search
   locations already try both `/config-repo` and `./config-repo`.
3. The identity healthcheck is `GET /actuator/health` on **8081**; `spring-boot-starter-actuator`
   is included.

### Rain (Eureka + RFC editor)

1. Identity registers with Eureka using the shared `eureka.client.service-url.defaultZone`. It does
   not need a discovery-server-specific client config beyond that.
2. Merge `docs/rfc/RFC-001-sections-identity.md` into §3 (context #1) and §6 (Security). The file is
   written as two paste-ready sections; test IDs point at the two test-case documents.
3. The service-token rule matters for the diagrams: Feign forwards the user's token when there is a
   request, and mints a 5-minute `SERVICE` token when there is not.

### Meg (expense + internal API contract)

1. Add the two identity internal endpoints to `docs/internal-api-contracts.md` exactly as in §2.3:
   raw `OfficerDTO`, not the public envelope.
2. The expense → identity fallback should use the `sub`/`officerId` already in the JWT if the call
   fails, per the plan.
3. If expense-service needs the caller's display name, call
   `GET /api/v1/internal/officers/{username}`; do not add a second endpoint shape.

### Everyone

* Add your module to the root `<modules>` once its `pom.xml` has content; `orgwise-common` must stay
  first.
* Use the shared security classes instead of copying them. If you copy `JwtFilter`, the two copies
  will drift on the next claim change.
* Keep the shared test secret only in `src/test/resources`; never in `src/main`.

## 5. Security decisions worth knowing

* Public registration always creates `ASSOCIATE`; only an ADMIN can change a role or deactivate an
  account. The server refuses self-demotion, self-deactivation and removal of the last active admin
  (409).
* Login returns the same message for an unknown username and a wrong password, so it cannot be used
  to enumerate accounts.
* Existing JWTs are not revoked when a role changes or an account is deactivated; the claim is a
  snapshot valid until `exp`. The TTL is configurable and rotating `JWT_SECRET` invalidates
  everything. This is documented as an accepted trade-off in RFC §6.7.
* The SPA stores the JWT in `localStorage`. The API uses an `Authorization` header (not a cookie),
  so CSRF does not apply; XSS is mitigated by React escaping and a bounded TTL, and an httpOnly
  cookie is the production upgrade.
* The default bootstrap admin (`admin` / `Admin@12345`) exists only to make the first run usable.
  Change it in any shared environment via `IDENTITY_ADMIN_PASSWORD`, and change it after first
  login.

## 6. Known gaps / follow-ups (not in Pat's scope)

* No refresh token, password-change or password-reset endpoints. A session simply expires after
  `jwt.ttl`.
* No login rate limiting / lockout. The gateway or an upstream proxy should add it.
* Config Server uses the native profile only. A shared deployment should switch to the Git profile
  (or Vault) and stop shipping the development secret.
* The frontend shell is minimal: `Layout` and `NavBar` are functional placeholders so Pat's pages
  compile and test. Aki owns the final visual shell.
* The eight `describe.todo` frontend files are intentional placeholders for the other members; the
  full suite is green because Vitest reports them as skipped.
