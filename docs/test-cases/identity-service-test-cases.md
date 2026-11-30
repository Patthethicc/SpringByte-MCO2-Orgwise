# Identity Service: Test Cases

**Owner:** Pat · **Module:** `identity-service` + Login/Register/Officer Management frontend · **Last run:** 2026-11-29

| Suite | Tests | Result | Coverage (JaCoCo) |
|---|---|---|---|
| Backend (JUnit 5, Mockito, MockMvc, `@DataJpaTest`/H2, full-stack `@SpringBootTest`) | **77** | all pass | **97.9% lines**, 83.0% branches (gate: 80% lines) |
| Frontend (Vitest + React Testing Library) | **46** | all pass | n/a |

The backend figures come from `identity-service/target/site/jacoco/jacoco.csv` after `./mvnw -pl identity-service -am verify`.
The frontend figure counts only Pat's `FE-AUTH-*` tests; the whole `frontend/` suite is 83 tests because it also contains Lui's 37 treasury tests.

## How to run

```bash
./mvnw -pl identity-service -am verify     # tests + JaCoCo report and 80% gate
open identity-service/target/site/jacoco/index.html

cd frontend
npm install
npm test -- src/__tests__/api/client.test.ts src/__tests__/auth src/__tests__/pages/LoginPage.test.tsx \
            src/__tests__/pages/RegisterPage.test.tsx src/__tests__/pages/OfficerManagementPage.test.tsx
npm run typecheck
```

Test IDs: `OF` Officer entity, `RL` Role, `OR` OfficerRepository, `CU` CustomUserDetailsService,
`AS` AuthService, `OS` OfficerService, `AC` AuthController, `OC` OfficerController,
`AOC` AdminOfficerController, `IC` InternalOfficerController, `IB` admin bootstrap,
`IT` end-to-end identity flow, `FE-AUTH` frontend.

## What the backend test suite proves

| Area | Test IDs |
|---|---|
| Officer invariants, text normalisation, activation | OF-01 – OF-06 |
| Role parsing (`ROLE_` prefix, case, unknown values) | RL-01 – RL-03 |
| Case-insensitive username/email lookups, active-admin count | OR-01 – OR-04 |
| Spring Security user loading and disabled accounts | CU-01 – CU-03 |
| Registration, login, JWT claims, `/auth/me` | AS-01 – AS-09 |
| Directory search, admin creation, role/status safety rules | OS-01 – OS-19 |
| Public auth HTTP contract | AC-01 – AC-07 |
| `/officers/me` contract | OC-01 – OC-02 |
| Admin-only HTTP contract and validation | AOC-01 – AOC-09 |
| Raw internal officer contract | IC-01 – IC-04 |
| First-admin bootstrap | IB-01 – IB-06 |
| Real filter chain + JWT claims end to end | IT-01 – IT-05 |

## API and security matrix

| Endpoint | Anonymous | ASSOCIATE | FINANCE_HEAD / OPERATIONS_HEAD | ADMIN |
|---|---|---|---|---|
| `POST /api/v1/auth/login` | 200 | 200 | 200 | 200 |
| `POST /api/v1/auth/register` | 201 (always creates ASSOCIATE) | 201 | 201 | 201 |
| `GET /api/v1/auth/me` | 401 | 200 | 200 | 200 |
| `GET /api/v1/officers/me` | 401 | 200 | 200 | 200 |
| `GET /api/v1/admin/officers` | 401 | 403 | 403 | 200 |
| `GET /api/v1/admin/officers/{id}` | 401 | 403 | 403 | 200 |
| `POST /api/v1/admin/officers` | 401 | 403 | 403 | 201 |
| `PATCH /api/v1/admin/officers/{id}/role` | 401 | 403 | 403 | 200 / 409 |
| `PATCH /api/v1/admin/officers/{id}/status` | 401 | 403 | 403 | 200 / 409 |
| `GET /api/v1/internal/officers/{username}` | 401 | 200 (raw DTO) | 200 | 200 |
| `GET /api/v1/internal/officers/by-id/{id}` | 401 | 200 (raw DTO) | 200 | 200 |

The gateway blocks `/api/v1/internal/**` from outside. Inside the network a user token or a
short-lived `SERVICE` token is required; identity re-validates it like every other service.

## Detailed test cases: backend

### Entities

#### `OfficerTest`

| ID | Group / method under test | Scenario and expected result | JUnit method |
|---|---|---|---|
| OF-01 | constructor | trims username/full name, keeps email as entered, starts active and stamps timestamps | `createsAnActiveOfficerAndTrimsText` |
| OF-02 | constructor | rejects blank username, null password hash, blank full name/email and null role | `rejectsMissingFields` |
| OF-03 | `changeRole()` | changes the role and rejects null | `changesRoleAndRejectsNull` |
| OF-04 | `activate()` / `deactivate()` | toggles the active flag in both directions | `togglesActivation` |
| OF-05 | `touch()` | refreshes `updatedAt` | `touchSetsTimestamps` |
| OF-06 | `equals()` / `hashCode()` | equality uses the database ID; unsaved officers are only equal to themselves | `equalityUsesTheDatabaseId` |

#### `RoleTest`

| ID | Group / method under test | Scenario and expected result | JUnit method |
|---|---|---|---|
| RL-01 | `from()` | parses exact names such as `ADMIN` and `FINANCE_HEAD` | `parsesExactNames` |
| RL-02 | `from()` | is case-insensitive, trims, and strips `ROLE_` | `parsesCaseInsensitivelyAndStripsThePrefix` |
| RL-03 | `from()` | rejects blank and unknown names with a clear message | `rejectsBlankAndUnknownNames` |

### Repositories

#### `OfficerRepositoryTest` (`@DataJpaTest`, H2 in MySQL mode)

| ID | Group / method under test | Scenario and expected result | JUnit method |
|---|---|---|---|
| OR-01 | `findByUsernameIgnoreCase` | finds `ANA.REYES` and returns empty for an unknown name | `findsUsernamesCaseInsensitively` |
| OR-02 | `existsByUsernameIgnoreCase` / `existsByEmailIgnoreCase` | detects taken values case-insensitively and returns false for free ones | `detectsTakenUsernamesAndEmails` |
| OR-03 | `countByRoleAndActiveTrue` | counts active admins only; inactive admins and other roles are excluded | `countsOnlyActiveOfficersWithARole` |
| OR-04 | `save` / `findById` | persists an officer and finds it by generated ID | `savesAndFindsById` |

### Security

#### `CustomUserDetailsServiceTest`

| ID | Group / method under test | Scenario and expected result | JUnit method |
|---|---|---|---|
| CU-01 | `loadUserByUsername` | returns username, hash, enabled flag and `ROLE_<role>` authority | `loadsAnActiveOfficerWithTheRoleAuthority` |
| CU-02 | `loadUserByUsername` | a deactivated officer is returned with `isEnabled() == false` | `reportsADeactivatedOfficerAsDisabled` |
| CU-03 | `loadUserByUsername` | throws `UsernameNotFoundException` for an unknown name | `rejectsAnUnknownUsername` |

### Services

#### `AuthServiceTest`

| ID | Group / method under test | Scenario and expected result | JUnit method |
|---|---|---|---|
| AS-01 | `register` | trims/lowercases username and email, hashes the password, always uses ASSOCIATE, issues a token with role and officerId, returns the configured TTL | `registerNormalisesAndIssuesAnAssociateToken` |
| AS-02 | `register` | rejects a taken username with 409-mapped `BusinessRuleException`; never saves | `registerRejectsATakenUsername` |
| AS-03 | `register` | rejects a taken email; never saves | `registerRejectsATakenEmail` |
| AS-04 | `login` | correct credentials issue a token whose parsed principal equals the officer | `loginIssuesATokenForCorrectCredentials` |
| AS-05 | `login` | an unknown username becomes `BadCredentialsException("Invalid username or password")` (no user enumeration) | `loginRejectsAnUnknownUsername` |
| AS-06 | `login` | a wrong password becomes `BadCredentialsException`; no second lookup | `loginRejectsAWrongPassword` |
| AS-07 | `login` | a deactivated account becomes `DisabledException` | `loginRejectsADeactivatedAccount` |
| AS-08 | `current` | returns the officer behind the JWT subject | `currentReturnsTheOfficer` |
| AS-09 | `current` | a deleted officer becomes `ResourceNotFoundException` | `currentRejectsADeletedOfficer` |

#### `OfficerServiceTest`

| ID | Group / method under test | Scenario and expected result | JUnit method |
|---|---|---|---|
| OS-01 | `getById` | returns the officer | `getByIdReturnsTheOfficer` |
| OS-02 | `getById` | missing ID becomes `ResourceNotFoundException` | `getByIdRejectsAMissingOfficer` |
| OS-03 | `getByUsername` | lookup is case-insensitive | `getByUsernameIsCaseInsensitive` |
| OS-04 | `getByUsername` | missing username becomes `ResourceNotFoundException` | `getByUsernameRejectsAMissingOfficer` |
| OS-05 | `me` | delegates to the username lookup | `meDelegatesToTheUsernameLookup` |
| OS-06 | `list` | applies search + role + active filters and maps the page | `listAppliesSearchRoleAndActiveFilters` |
| OS-07 | `list` | all filters may be null | `listAllowsAllFiltersToBeNull` |
| OS-08 | `list` | a blank search is ignored | `listIgnoresABlankSearch` |
| OS-09 | `create` | normalises text, hashes the password, keeps the requested role | `createNormalisesAndSaves` |
| OS-10 | `create` | rejects a taken username | `createRejectsATakenUsername` |
| OS-11 | `create` | rejects a taken email | `createRejectsATakenEmail` |
| OS-12 | `changeRole` | same role is a no-op and does not save | `changeRoleReturnsUnchangedWhenTheRoleIsTheSame` |
| OS-13 | `changeRole` | an admin cannot remove their own admin role | `changeRoleRejectsSelfDemotion` |
| OS-14 | `changeRole` | the last active admin cannot be demoted | `changeRoleProtectsTheLastAdmin` |
| OS-15 | `changeRole` | a valid change is saved and returned | `changeRoleUpdatesAndSaves` |
| OS-16 | `setActive` | same state is a no-op and does not save | `setActiveReturnsUnchangedWhenTheStateMatches` |
| OS-17 | `setActive` | an admin cannot deactivate their own account | `setActiveRejectsSelfDeactivation` |
| OS-18 | `setActive` | the last active admin cannot be deactivated | `setActiveProtectsTheLastAdmin` |
| OS-19 | `setActive` | deactivates and reactivates | `setActiveDeactivatesAndReactivates` |

### Controllers

All controller tests are `@WebMvcTest` slices with the real `SecurityConfig`, the shared `JwtFilter`,
the real exception handler and mock services. `TestTokens` mints HS256 tokens with the test secret.

#### `AuthControllerTest`

| ID | Group / method under test | Scenario and expected result | JUnit method |
|---|---|---|---|
| AC-01 | `POST /auth/login` | 200 with `success`, token and officer in the envelope | `loginReturnsTheTokenEnvelope` |
| AC-02 | `POST /auth/login` | `{}` is 400 with `details.username` and `details.password` | `loginRejectsAnEmptyBody` |
| AC-03 | `POST /auth/login` | malformed JSON is 400 "Malformed JSON request body" | `loginRejectsMalformedJson` |
| AC-04 | `POST /auth/register` | 201 with the token | `registerReturns201AndTheToken` |
| AC-05 | `POST /auth/register` | an invalid email is 400 with `details.email` | `registerRejectsAnInvalidEmail` |
| AC-06 | `GET /auth/me` | returns the officer from the JWT subject | `meReturnsTheSignedInOfficer` |
| AC-07 | `GET /auth/me` | anonymous is 401 with the JSON error body | `meRequiresAToken` |

#### `OfficerControllerTest`

| ID | Group / method under test | Scenario and expected result | JUnit method |
|---|---|---|---|
| OC-01 | `GET /officers/me` | returns the signed-in officer | `meReturnsTheSignedInOfficer` |
| OC-02 | `GET /officers/me` | anonymous is 401 | `meRequiresAToken` |

#### `AdminOfficerControllerTest`

| ID | Group / method under test | Scenario and expected result | JUnit method |
|---|---|---|---|
| AOC-01 | `GET /admin/officers` | admin gets a page; search/role/active are parsed | `listReturnsAPageForAnAdmin` |
| AOC-02 | `GET /admin/officers` | an associate gets 403 | `listRejectsAnAssociate` |
| AOC-03 | `GET /admin/officers` | anonymous gets 401 | `listRequiresAToken` |
| AOC-04 | `GET /admin/officers?role=wizard` | unknown role is 400 "Unknown role: wizard" | `listRejectsAnUnknownRoleFilter` |
| AOC-05 | `GET /admin/officers/{id}` | returns one officer | `getReturnsOneOfficer` |
| AOC-06 | `POST /admin/officers` | 201 with the requested role | `createReturns201` |
| AOC-07 | `POST /admin/officers` | missing fields are 400 with field details | `createRejectsMissingFields` |
| AOC-08 | `PATCH /admin/officers/{id}/role` | the admin's JWT subject is passed to the service | `changeRoleUsesTheAdminIdentity` |
| AOC-09 | `PATCH /admin/officers/{id}/status` | deactivation returns the inactive officer | `changeStatusDeactivates` |

#### `InternalOfficerControllerTest`

| ID | Group / method under test | Scenario and expected result | JUnit method |
|---|---|---|---|
| IC-01 | `GET /internal/officers/{username}` | raw `OfficerDTO` JSON with no `success` envelope | `byUsernameReturnsRawOfficerJson` |
| IC-02 | `GET /internal/officers/by-id/{id}` | raw `OfficerDTO` JSON | `byIdReturnsRawOfficerJson` |
| IC-03 | internal endpoints | anonymous is 401 | `internalEndpointsRequireAToken` |
| IC-04 | unknown officer | 404 with the service message | `anUnknownOfficerIs404` |

### Bootstrap

#### `IdentityBootstrapConfigurationTest`

| ID | Group / method under test | Scenario and expected result | JUnit method |
|---|---|---|---|
| IB-01 | `bootstrap` | `enabled=false` does nothing | `skipsWhenDisabled` |
| IB-02 | `bootstrap` | an existing active admin means nothing is created | `skipsWhenAnActiveAdminAlreadyExists` |
| IB-03 | `bootstrap` | an existing username (any role) is never overwritten | `leavesAnExistingUsernameUntouched` |
| IB-04 | `bootstrap` | a blank password is refused | `skipsABlankPassword` |
| IB-05 | `bootstrap` | with no active admin it creates one BCrypt-protected ADMIN | `createsTheFirstAdmin` |
| IB-06 | `BootstrapProperties` | defaults are usable and every setter is wired | `defaultPropertiesAreUsable` |

### End-to-end

#### `IdentityFlowIntegrationTest` (`@SpringBootTest` + real filter chain, H2)

| ID | Group / method under test | Scenario and expected result | JUnit method |
|---|---|---|---|
| IT-01 | context | the full context starts with the shared security beans | `contextLoadsWithTheSharedSecurityBeans` |
| IT-02 | login → me | a real login token is accepted by `/auth/me` and carries ADMIN | `loginThenMeUsesTheJwtClaims` |
| IT-03 | login | a wrong password is 401 with the JSON message | `aWrongPasswordIs401` |
| IT-04 | register → internal | registration creates ASSOCIATE and its token can call the raw internal lookup | `registerCreatesAnAssociateWhoCanUseInternalLookups` |
| IT-05 | login | a deactivated officer is 401 "This account has been deactivated" | `aDeactivatedOfficerCannotLogin` |

## Detailed test cases: frontend

All tests use Vitest + React Testing Library, `MemoryRouter`, mocked auth/API modules and explicit
`cleanup()`. `client.test.ts` captures the Axios interceptors rather than making HTTP calls.

### Shared client

| ID | Scenario and expected result | File |
|---|---|---|
| FE-AUTH-01 | the Axios client targets `/api/v1` | `client.test.ts` |
| FE-AUTH-02 | a stored JWT becomes `Authorization: Bearer …` | `client.test.ts` |
| FE-AUTH-03 | no header is sent when signed out | `client.test.ts` |
| FE-AUTH-04 | a protected 401 clears the token and broadcasts `orgwise:unauthorized` | `client.test.ts` |
| FE-AUTH-05 | a 401 from `/auth/login` does not destroy an existing session | `client.test.ts` |
| FE-AUTH-06 | non-401 failures pass through unchanged | `client.test.ts` |
| FE-AUTH-07 | `isPublicAuthRequest` recognises login and registration | `client.test.ts` |
| FE-AUTH-08 | other and missing URLs count as protected | `client.test.ts` |
| FE-AUTH-09 | `describeApiError` prefers the first field-level validation message | `client.test.ts` |
| FE-AUTH-10 | falls back to the server message, then the caller's fallback | `client.test.ts` |
| FE-AUTH-11 | network failures get a human-readable message | `client.test.ts` |

### Session

| ID | Scenario and expected result | File |
|---|---|---|
| FE-AUTH-12 | starts anonymous and ready when nothing is stored | `AuthContext.test.tsx` |
| FE-AUTH-13 | sign-in persists token + officer and exposes the officer | `AuthContext.test.tsx` |
| FE-AUTH-14 | sign-out clears both storage keys and state | `AuthContext.test.tsx` |
| FE-AUTH-15 | a stored token is validated with `/auth/me`; the officer snapshot is refreshed | `AuthContext.test.tsx` |
| FE-AUTH-16 | a rejected stored token signs the officer out | `AuthContext.test.tsx` |
| FE-AUTH-17 | the global 401 event signs the officer out | `AuthContext.test.tsx` |
| FE-AUTH-18 | `useAuth` outside the provider throws a clear error | `AuthContext.test.tsx` |
| FE-AUTH-19 | `ProtectedRoute` waits while a stored session is validated | `ProtectedRoute.test.tsx` |
| FE-AUTH-20 | anonymous visitors are redirected to `/login` | `ProtectedRoute.test.tsx` |
| FE-AUTH-21 | a disallowed role sees "Access denied", not the page | `ProtectedRoute.test.tsx` |
| FE-AUTH-22 | an allowed role sees the page | `ProtectedRoute.test.tsx` |
| FE-AUTH-23 | omitting roles allows any signed-in officer | `ProtectedRoute.test.tsx` |

### Login

| ID | Scenario and expected result | File |
|---|---|---|
| FE-AUTH-24 | renders username, password and submit controls | `LoginPage.test.tsx` |
| FE-AUTH-25 | trims the username, signs in and goes home | `LoginPage.test.tsx` |
| FE-AUTH-26 | returns to the page the visitor originally requested (`state.from`) | `LoginPage.test.tsx` |
| FE-AUTH-27 | bad credentials show the server message and stay on the page | `LoginPage.test.tsx` |
| FE-AUTH-28 | the button is disabled and says "Signing in…" while pending | `LoginPage.test.tsx` |
| FE-AUTH-29 | links to registration | `LoginPage.test.tsx` |

### Registration

| ID | Scenario and expected result | File |
|---|---|---|
| FE-AUTH-30 | explains that public registration creates an Associate | `RegisterPage.test.tsx` |
| FE-AUTH-31 | an empty form shows all required-field errors without calling the API | `RegisterPage.test.tsx` |
| FE-AUTH-32 | rejects a malformed username/email and mismatched passwords | `RegisterPage.test.tsx` |
| FE-AUTH-33 | trims values, registers and goes home | `RegisterPage.test.tsx` |
| FE-AUTH-34 | shows a server conflict such as a taken username | `RegisterPage.test.tsx` |
| FE-AUTH-35 | the button is disabled and says "Creating account…" while pending | `RegisterPage.test.tsx` |
| FE-AUTH-36 | links back to sign in | `RegisterPage.test.tsx` |

### Officer Management

| ID | Scenario and expected result | File |
|---|---|---|
| FE-AUTH-37 | lists officer name, username, email, role and status | `OfficerManagementPage.test.tsx` |
| FE-AUTH-38 | applies search, role and status filters (page resets to 0) | `OfficerManagementPage.test.tsx` |
| FE-AUTH-39 | shows an empty state when nothing matches | `OfficerManagementPage.test.tsx` |
| FE-AUTH-40 | shows a load error | `OfficerManagementPage.test.tsx` |
| FE-AUTH-41 | pages forward through the directory | `OfficerManagementPage.test.tsx` |
| FE-AUTH-42 | changing a role calls the API and confirms the new label | `OfficerManagementPage.test.tsx` |
| FE-AUTH-43 | surfaces a server rule violation such as the last admin | `OfficerManagementPage.test.tsx` |
| FE-AUTH-44 | deactivation asks for confirmation, then calls the API and closes the dialog | `OfficerManagementPage.test.tsx` |
| FE-AUTH-45 | cancelling the dialog leaves the account active | `OfficerManagementPage.test.tsx` |
| FE-AUTH-46 | reactivation is immediate and needs no dialog | `OfficerManagementPage.test.tsx` |

## Notes

* The three identity rules that protect the system from lockout are tested twice: once in
  `OfficerServiceTest` and once through the real HTTP slice (`AOC-*`). The integration test also
  proves a token minted by identity is accepted by the same filter chain that guards the internal API.
* Uncovered lines are defensive branches (bootstrap property fallbacks and unreachable exception
  mappings), not business rules.
* The frontend tests mock the auth context/API modules, so they prove rendering and interaction
  logic. The server remains the authority for roles and the last-admin rules.
