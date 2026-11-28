# orgwise-common + Config Server: Test Cases

**Owner:** Pat · **Modules:** `orgwise-common`, `config-server`, `config-repo/` · **Last run:** 2026-11-29

| Suite | Tests | Result | Coverage (JaCoCo) |
|---|---|---|---|
| `orgwise-common` (JUnit 5, Mockito, `MockHttpServletRequest/Response`) | **50** | all pass | **100% lines**, 87.1% branches (gate: 80% lines) |
| `config-server` (JUnit 5, MockMvc, native profile) | **3** | all pass | entry-point class excluded; 3 end-to-end assertions (see note) |

The Config Server has one production class, `ConfigServerApplication`, which is excluded from the
JaCoCo gate like every other Boot entry point. Its behaviour is covered end-to-end instead: the
tests start the real server against a temporary config repo and fetch configuration over HTTP.
`orgwise-common` is a plain library JAR (no Boot repackage), so it is measured as a normal module.

## How to run

```bash
./mvnw -pl orgwise-common,config-server -am verify
open orgwise-common/target/site/jacoco/index.html
open config-server/target/site/jacoco/index.html

# The server can also be checked by hand:
./mvnw -pl config-server spring-boot:run
curl http://localhost:8888/application/default
curl http://localhost:8888/identity-service/default
```

Test IDs: `JT` JwtUtil, `JF` JwtFilter, `JP` JwtPrincipal, `SH` security handlers,
`FI` FeignAuthInterceptor, `CD` common DTOs, `CE` common exceptions, `GE` GlobalExceptionHandler,
`CS` Config Server.

## What the shared module guarantees

| Area | Test IDs |
|---|---|
| JWT minting/parsing, claims, expiry, signature, service tokens | JT-01 – JT-13 |
| Bearer-token filter behaviour | JF-01 – JF-05 |
| Principal role matching and `CurrentOfficer` | JP-01 – JP-06 |
| JSON 401/403 writers | SH-01 – SH-03 |
| Feign token forwarding and service-token fallback | FI-01 – FI-04 |
| `ApiResponseDTO`, `PageResponseDTO`, `ErrorResponseDTO` | CD-01 – CD-04 |
| Shared exception types | CE-01 – CE-03 |
| Exception-to-HTTP mapping | GE-01 – GE-13 |
| Config Server serving shared and service-specific files | CS-01 – CS-03 |

## Detailed test cases

### JWT

#### `JwtUtilTest`

| ID | Group / method under test | Scenario and expected result | JUnit method |
|---|---|---|---|
| JT-01 | `generateToken` / `parse` | a user token round-trips subject, role and officerId | `generatesAndParsesAUserToken` |
| JT-02 | `generateToken` | a `role_admin` input is normalised to `ADMIN` | `normalisesRolePrefixAndCase` |
| JT-03 | `parse` | accepts a numeric-string `officerId` from another issuer | `acceptsANumericStringOfficerIdFromAnotherIssuer` |
| JT-04 | `parse` | a non-numeric `officerId` becomes `null` instead of failing the request | `returnsNullOfficerIdWhenTheClaimIsNotANumber` |
| JT-05 | `parse` | a blank token is rejected with "empty" | `rejectsABlankToken` |
| JT-06 | `parse` | a token without the `role` claim is rejected | `rejectsATokenWithoutARoleClaim` |
| JT-07 | `parse` | an expired token raises `ExpiredJwtException` | `rejectsAnExpiredToken` |
| JT-08 | `parse` | a token signed with another key raises `JwtException` | `rejectsATokenSignedWithAnotherKey` |
| JT-09 | `generateToken` | blank username, null role and zero TTL are rejected | `requiresUsernameRoleAndPositiveTtlWhenMinting` |
| JT-10 | `generateServiceToken` | mints role `SERVICE` with no officerId | `mintsAServiceTokenWithNoOfficerId` |
| JT-11 | `generateServiceToken` | a blank service name is rejected | `requiresAServiceName` |
| JT-12 | `defaultTtl` / `serviceTtl` | expose the configured lifetimes | `exposesTheConfiguredLifetimes` |
| JT-13 | constructor | non-positive configured lifetimes are rejected | `rejectsNonPositiveConfiguredLifetimes` |

#### `JwtFilterTest`

| ID | Group / method under test | Scenario and expected result | JUnit method |
|---|---|---|---|
| JF-01 | `doFilterInternal` | a valid bearer token sets a `JwtPrincipal` authentication with `ROLE_<role>` | `authenticatesAValidBearerToken` |
| JF-02 | `doFilterInternal` | no header leaves the context empty and continues the chain | `leavesTheContextEmptyWithoutAHeader` |
| JF-03 | `doFilterInternal` | an invalid token leaves the context empty | `leavesTheContextEmptyForAnInvalidToken` |
| JF-04 | `doFilterInternal` | a non-Bearer header is ignored | `ignoresAHeaderThatIsNotBearer` |
| JF-05 | `doFilterInternal` | an existing authentication is never replaced | `doesNotReplaceAnExistingAuthentication` |

#### `JwtPrincipalTest`

| ID | Group / method under test | Scenario and expected result | JUnit method |
|---|---|---|---|
| JP-01 | `hasAnyRole` | matches a role case-insensitively | `matchesARoleCaseInsensitively` |
| JP-02 | `hasAnyRole` | accepts candidates with the `ROLE_` prefix | `acceptsTheRolePrefix` |
| JP-03 | `hasAnyRole` | rejects other roles and null candidates | `rejectsOtherRolesAndNulls` |
| JP-04 | `toString` | renders the username (used in logs) | `toStringIsTheUsername` |
| JP-05 | `CurrentOfficer.get` | returns the principal from the security context and rejects anonymous callers | `currentOfficerReturnsThePrincipalAndRejectsAnonymous` |
| JP-06 | test cleanup | the security context is cleared between tests | `cleanup` |

### Security error responses

#### `SecurityHandlersTest`

| ID | Group / method under test | Scenario and expected result | JUnit method |
|---|---|---|---|
| SH-01 | `CustomAuthenticationEntryPoint.commence` | writes JSON 401 with "Authentication required" | `entryPointWritesAJson401` |
| SH-02 | `CustomAccessDeniedHandler.handle` | writes JSON 403 with a permission message | `accessDeniedHandlerWritesAJson403` |
| SH-03 | `CustomAuthenticationEntryPoint.write` | includes the request path and the supplied message | `writeIncludesTheRequestPath` |

### Feign

#### `FeignAuthInterceptorTest`

| ID | Group / method under test | Scenario and expected result | JUnit method |
|---|---|---|---|
| FI-01 | `apply` | forwards the caller's bearer token unchanged | `forwardsTheCallersBearerToken` |
| FI-02 | `apply` | with no request context, mints a short-lived service token | `mintsAServiceTokenWhenThereIsNoRequest` |
| FI-03 | `apply` | a non-Bearer incoming header also falls back to a service token | `mintsAServiceTokenWhenTheIncomingHeaderIsNotBearer` |
| FI-04 | `apply` | an explicit `Authorization` header on the Feign template is never overwritten | `doesNotOverwriteAnExplicitAuthorizationHeader` |

The interceptor is `@ConditionalOnClass(feign.RequestInterceptor)` and is `@Component`, so it is
picked up automatically by services that use OpenFeign and ignored by services that do not.

### DTOs

#### `CommonDtoTest`

| ID | Group / method under test | Scenario and expected result | JUnit method |
|---|---|---|---|
| CD-01 | `ApiResponseDTO.ok` | marks success and stamps the time | `okEnvelopeMarksSuccessAndStampsTheTime` |
| CD-02 | `ApiResponseDTO.ok` | accepts a null payload | `okEnvelopeAcceptsNullData` |
| CD-03 | `PageResponseDTO.from` | maps Spring `Page` content and metadata | `pageResponseMapsContentAndMetadata` |
| CD-04 | `ErrorResponseDTO` | carries status, message and path | `errorResponseCarriesStatusAndPath` |

### Exceptions

#### `CommonExceptionTest`

| ID | Group / method under test | Scenario and expected result | JUnit method |
|---|---|---|---|
| CE-01 | `ResourceNotFoundException` | keeps its message | `resourceNotFoundKeepsItsMessage` |
| CE-02 | `BusinessRuleException` | keeps message and cause | `businessRuleKeepsMessageAndCause` |
| CE-03 | `ServiceUnavailableException` | keeps message and cause | `serviceUnavailableKeepsMessageAndCause` |

#### `GlobalExceptionHandlerTest`

| ID | Group / method under test | Scenario and expected result | JUnit method |
|---|---|---|---|
| GE-01 | `handleNotFound` | `ResourceNotFoundException` → 404 | `mapsMissingResourcesTo404` |
| GE-02 | `handleBusinessRule` | `BusinessRuleException` → 409 | `mapsBusinessRulesTo409` |
| GE-03 | `handleUnavailable` | `ServiceUnavailableException` → 503 | `mapsUnavailableDependenciesTo503` |
| GE-04 | `handleIntegrityViolation` | `DataIntegrityViolationException` → 409 without leaking SQL | `mapsIntegrityViolationsTo409WithoutLeakingSql` |
| GE-05 | `handleValidation` | bean validation → 400 with field details | `mapsBeanValidationFailuresTo400WithFieldDetails` |
| GE-06 | `handleMalformedJson` | unreadable body → 400 "Malformed JSON request body" | `mapsMalformedJsonTo400` |
| GE-07 | `handleTypeMismatch` | wrong query/path type → 400 naming the parameter | `mapsTypeMismatchTo400WithTheParameterName` |
| GE-08 | `handleIllegalArgument` | `IllegalArgumentException` → 400 | `mapsIllegalArgumentsTo400` |
| GE-09 | `handleNoResource` | unknown static resource → 404 | `mapsUnknownResourcesTo404` |
| GE-10 | `handleAccessDenied` | `AccessDeniedException` → 403 | `mapsAccessDeniedTo403` |
| GE-11 | `handleAuthentication` | `AuthenticationException` → 401 | `mapsAuthenticationFailuresTo401` |
| GE-12 | `handleUnexpected` | anything else → 500 without internal details | `mapsUnexpectedErrorsTo500` |
| GE-13 | `handleNoResource` signature | still compiles against the framework's `NoResourceFoundException` | `noResourceHandlerCompilesAgainstTheFrameworkSignature` |

### Config Server

#### `ConfigServerApplicationTest`

Runs the real server with `spring.profiles.active=native` and
`spring.cloud.config.server.native.search-locations=file:src/test/resources/config-repo-test`.

| ID | Group / method under test | Scenario and expected result | JUnit method |
|---|---|---|---|
| CS-01 | `GET /application/default` | every service receives the shared file (`shared-value`) | `servesSharedConfigurationToEveryService` |
| CS-02 | `GET /identity-service/default` | the service-specific file is merged and its `name` is correct | `servesIdentityServiceSpecificConfiguration` |
| CS-03 | `GET /actuator/health` | the Compose healthcheck gets `{"status":"UP"}` | `reportsHealthyForTheComposeHealthcheck` |

## Notes

* The common module's 100% line coverage includes the security handlers and the Feign fallback
  paths. The remaining branch gaps are null-guard combinations in `JwtUtil`/`JwtPrincipal`.
* `GlobalExceptionHandler` is deliberately not annotated with `@RestControllerAdvice`; each service
  extends it. That is why the tests call the handler methods directly instead of booting a web app.
* `config-repo/application.yml` holds the shared JWT secret, TTLs, Eureka URL and Resilience4J
  defaults. `config-repo/identity-service.yml` adds the identity datasource and bootstrap settings.
