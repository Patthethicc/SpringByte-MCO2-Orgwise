// Scene list for the Orgwise codebase walkthrough video.
// kind: title | bullets | code | diagram
// code scenes pull the real lines from the repository (from/to are regexes, inclusive).

const CHAPTERS = [
  'Introduction',
  'Architecture',
  'Infrastructure',
  'Shared library',
  'API Gateway',
  'Identity service',
  'Event service',
  'Expense service',
  'Treasury service',
  'Reporting service',
  'Frontend',
  'Live demo',
  'End to end and testing',
];

const EX = 'expense-service/src/main/java/com/fintech/orgwise/expense/';
const TR = 'treasury-service/src/main/java/com/fintech/orgwise/treasury/';
const RP = 'reporting-service/src/main/java/com/fintech/orgwise/reporting/';
const ID = 'identity-service/src/main/java/com/fintech/orgwise/identity/';
const EV = 'event-service/src/main/java/com/fintech/orgwise/event/';
const GW = 'api-gateway/src/main/java/com/fintech/orgwise/gateway/';
const CM = 'orgwise-common/src/main/java/com/fintech/orgwise/common/';

const SCENES = [
  // ───────────────────────── 0. Introduction
  {
    chapter: 0, kind: 'title',
    title: 'Orgwise',
    subtitle: 'A codebase walkthrough of a microservice finance system for student organizations',
    narration:
      "Hi everyone, and welcome to the Orgwise codebase walkthrough. In this video we'll go through the whole system, " +
      "service by service, and look at the actual code that makes each part work. By the end you should understand " +
      "how a request travels through the system and why each piece is designed the way it is.",
  },
  {
    chapter: 0, kind: 'bullets',
    title: 'What Orgwise does',
    bullets: [
      'The President creates an event with a planned budget',
      'An Associate drafts and submits an expense against that event',
      'Officers approve it in stages: Finance Head, Operations Head, then the President for large amounts',
      'The Finance Head pays the approved expense from the treasury',
      'Reports combine budgets, reservations and payments for each event',
    ],
    narration:
      "Orgwise helps a student organization manage its money. The President creates an event and gives it a planned budget. " +
      "An Associate drafts an expense against that event and submits it. Officers then approve it in stages: first the " +
      "Finance Head, then the Operations Head, and for large amounts, the President. Once it is fully approved, the Finance " +
      "Head pays it out of the treasury. Finally, the reporting service pulls all of this together so officers can see " +
      "how much of each budget is planned, reserved and actually spent.",
  },
  {
    chapter: 0, kind: 'table',
    title: 'Who built what',
    columns: ['Member', 'Domain service', 'Shared deliverables'],
    rows: [
      ['Pat', 'Identity', 'Config Server, common authentication code'],
      ['Rain', 'Events and budgets', 'Eureka, architecture diagrams, RFC editor'],
      ['Meg', 'Expenses and approvals', 'Internal API contracts'],
      ['Lui', 'Treasury and transfers', 'MySQL initialization, Docker Compose'],
      ['Aki', 'Reporting', 'Gateway, frontend shell, finance dashboard, README, Postman'],
    ],
    narration:
      "The project is split into five domain services, and each team member owns one. Pat owns Identity, plus the Config " +
      "Server and the shared authentication code. Rain owns Events and the Eureka discovery server. Meg owns Expenses and " +
      "the internal API contracts. Lui owns Treasury, the MySQL setup and Docker Compose. And Aki owns Reporting, the " +
      "gateway and the frontend dashboard.",
  },

  // ───────────────────────── 1. Architecture
  {
    chapter: 1, kind: 'diagram', diagram: 'architecture',
    title: 'System architecture',
    narration:
      "Here is the big picture. Every request from the React app or from Postman goes to one place: the API Gateway on " +
      "port 8080. The gateway checks the token and routes the request to one of five services: Identity, Event, Expense, " +
      "Treasury or Reporting. The services find each other through Eureka, the discovery server, and they all load their " +
      "settings from the Config Server. Some services also call each other. Treasury calls Expense when it pays something, " +
      "and Reporting reads from Event, Expense and Treasury to build its reports.",
  },
  {
    chapter: 1, kind: 'code', lang: 'sql',
    title: 'One database per service',
    file: 'db/init/01-create-schemas.sql',
    from: '^-- Orgwise', to: 'orgwise_reporting',
    highlight: ['CREATE DATABASE'],
    notes: [
      'Five schemas, one for each bounded context',
      'Each service gets its own MySQL user (02-create-users.sh)',
      'No service reads another service\'s tables',
    ],
    narration:
      "Each service owns its own data. This script runs the first time the MySQL container starts, and creates five " +
      "separate schemas: identity, event, expense, treasury and reporting. A second script creates a separate database " +
      "user for each service. That means no service can reach into another service's tables. If Reporting needs expense " +
      "figures, it has to ask the Expense service through its API.",
  },
  {
    chapter: 1, kind: 'bullets',
    title: 'Running the stack with Docker Compose',
    bullets: [
      'mysql: shared server, five schemas (host port 3307)',
      'config-server and discovery-server start first',
      'identity, event, expense, treasury and reporting services',
      'api-gateway on port 8080, the only public API entry point',
      'frontend: React app served by nginx on port 3000',
    ],
    narration:
      "Docker Compose runs the whole stack. MySQL starts first, then the Config Server and the Eureka discovery server, " +
      "then the five domain services, and finally the gateway and the frontend. Only the gateway, on port 8080, and the " +
      "frontend, on port 3000, are meant to be opened by users. Passwords and the shared JWT secret come from a dot env " +
      "file, so no secrets are written into the code.",
  },

  // ───────────────────────── 2. Infrastructure
  {
    chapter: 2, kind: 'bullets',
    title: 'Config Server and Eureka',
    bullets: [
      'ConfigServerApplication serves the files in config-repo/',
      'application.yml holds settings every service shares',
      '<service>.yml holds one service\'s own settings',
      'DiscoveryServerApplication runs Eureka on port 8761',
      'Services call each other by name, for example lb://expense-service',
    ],
    narration:
      "Two small applications support everything else. The Config Server serves the files in the config-repo folder. " +
      "The shared application dot yml applies to every service, and each service also has its own file with its database " +
      "and service-specific settings. Eureka is the discovery server. When a service starts, it registers itself, so the " +
      "others can call it by name instead of by a hard-coded address.",
  },
  {
    chapter: 2, kind: 'code', lang: 'yaml',
    title: 'Shared circuit breaker settings',
    file: 'config-repo/application.yml',
    from: '^resilience4j:', to: 'automatic-transition-from-open-to-half-open-enabled',
    highlight: ['failure-rate-threshold', 'wait-duration-in-open-state', 'sliding-window-size'],
    notes: [
      'Looks at the last 10 calls to a service',
      'Opens the breaker when half of them fail',
      'Waits 10 seconds, then lets 3 test calls through',
    ],
    narration:
      "One important shared setting is the circuit breaker. Whenever one service calls another, Resilience4j watches " +
      "the last ten calls. If half of them fail, the breaker opens, and further calls fail immediately instead of " +
      "waiting on a service that is down. After ten seconds it lets three test calls through, and if they succeed, " +
      "traffic flows normally again. A 4xx answer, like a validation error, does not count as a failure, because the " +
      "service is still up.",
  },

  // ───────────────────────── 3. Shared library
  {
    chapter: 3, kind: 'code', lang: 'java',
    title: 'JwtUtil.generateToken',
    file: CM + 'security/JwtUtil.java',
    from: 'public String generateToken\\(String username, String role, Long officerId, Duration ttl\\)',
    to: 'signWith\\(key, SignatureAlgorithm.HS256\\).compact\\(\\);',
    highlight: ['.claim(ROLE_CLAIM', 'builder.claim(OFFICER_ID_CLAIM', 'signWith(key'],
    notes: [
      'Subject is the username',
      'Claims carry the role and the officer ID',
      'Signed with HS256 using the shared secret',
      'Default lifetime: 8 hours',
    ],
    narration:
      "Now the shared library, orgwise-common. Every service uses it for security. JwtUtil creates and reads the login " +
      "tokens. generateToken checks that a username and a role are present, then builds a token with the username as " +
      "the subject, the role and the officer ID as claims, and an expiry time. By default a token lasts eight hours. " +
      "It is signed with HS256 using a secret key that all services share.",
  },
  {
    chapter: 3, kind: 'code', lang: 'java',
    title: 'JwtUtil.parse',
    file: CM + 'security/JwtUtil.java',
    from: 'public JwtPrincipal parse\\(String token\\)', to: '^    }$',
    highlight: ['parseClaimsJws(token)', 'new JwtPrincipal'],
    notes: [
      'Verifies the signature and the expiry',
      'Rejects tokens with no role',
      'Returns a JwtPrincipal: officer ID, username, role',
    ],
    narration:
      "parse does the reverse. It verifies the signature and the expiry date. If someone changed the token or it has " +
      "expired, this throws an exception. It also rejects any token without a role. If everything checks out, it returns " +
      "a JwtPrincipal, a small record holding the officer ID, the username and the role. The rest of the code works with " +
      "that record instead of the raw token.",
  },
  {
    chapter: 3, kind: 'code', lang: 'java',
    title: 'JwtFilter.doFilterInternal',
    file: CM + 'security/JwtFilter.java',
    from: 'protected void doFilterInternal', to: 'chain.doFilter\\(request, response\\);',
    highlight: ['jwtUtil.parse', 'SimpleGrantedAuthority("ROLE_"', 'setAuthentication'],
    notes: [
      'Runs once on every request',
      'Valid token: puts the officer in the security context',
      'Invalid token: request continues as anonymous',
      'Spring Security then answers 401 or 403',
    ],
    narration:
      "JwtFilter runs once on every request that reaches a service. It reads the Authorization header, and if it holds " +
      "a Bearer token, parses it. On success it stores the officer in Spring Security's context with an authority like " +
      "ROLE underscore FINANCE underscore HEAD. That is what makes annotations like PreAuthorize hasRole work in the " +
      "controllers. If the token is bad, the filter clears the context and lets Spring Security reject the request.",
  },
  {
    chapter: 3, kind: 'bullets',
    title: 'The rest of orgwise-common',
    bullets: [
      'Roles: constants for ADMIN, PRESIDENT, FINANCE_HEAD, OPERATIONS_HEAD, ASSOCIATE and SERVICE',
      'CurrentOfficer: reads the logged-in officer from the security context',
      'FeignAuthInterceptor: forwards the caller\'s token on service-to-service calls',
      '  ...or a 5-minute SERVICE token for background work with no user',
      'BaseGlobalExceptionHandler: one JSON error format for every service',
      'ApiResponseDTO and PageResponseDTO: shared response envelopes',
    ],
    narration:
      "The rest of the shared library keeps the services consistent. Roles holds the role names as constants, including a " +
      "special SERVICE role. CurrentOfficer is a helper for getting the logged-in officer. FeignAuthInterceptor adds a " +
      "token to every call one service makes to another. During a user's request it forwards that user's own token, so " +
      "permissions follow the request. For background jobs with no user, it creates a short-lived service token instead. " +
      "And the base exception handler and response envelopes make sure every service returns success and error responses " +
      "in the same JSON shape.",
  },

  // ───────────────────────── 4. API Gateway
  {
    chapter: 4, kind: 'code', lang: 'java',
    title: 'RouteConfiguration.publicApiRoutes',
    file: GW + 'config/RouteConfiguration.java',
    from: 'public RouteLocator publicApiRoutes', to: '\\.build\\(\\);',
    highlight: ['.uri("lb://'],
    notes: [
      'Each path prefix maps to one service',
      'lb:// means: look the service up in Eureka and load-balance',
      'Internal paths are deliberately not routed',
    ],
    narration:
      "Now the API Gateway, built on Spring Cloud Gateway. RouteConfiguration decides where each request goes. Paths " +
      "starting with auth, officers or admin officers go to Identity. Events go to the Event service, expenses to Expense, " +
      "treasury and transfers to Treasury, and reports to Reporting. The lb prefix means the gateway looks the service up " +
      "in Eureka and load-balances across its instances.",
  },
  {
    chapter: 4, kind: 'code', lang: 'java',
    title: 'JwtAuthenticationFilter.filter (gateway)',
    file: GW + 'filter/JwtAuthenticationFilter.java',
    from: 'public Mono<Void> filter', to: 'return exchange.getResponse\\(\\).setComplete\\(\\);',
    highlight: ['isPublicAuth', 'jwtUtil.parse', 'HttpStatus.UNAUTHORIZED'],
    notes: [
      'Login and register are public',
      'Every other /api/v1 call needs a valid Bearer token',
      'Bad or missing token: 401 before the service is reached',
      'Services still check roles themselves',
    ],
    narration:
      "The gateway's JWT filter is the first security check. Login and register are public, so they pass straight " +
      "through. Every other API call must carry exactly one valid Bearer token. If the token is missing, expired or " +
      "forged, the gateway answers 401 right away, and the request never reaches a service. The gateway only checks that " +
      "the token is valid. Each service still checks whether that officer's role is allowed to do the specific action.",
  },
  {
    chapter: 4, kind: 'code', lang: 'java',
    title: 'InternalPathBlockFilter',
    file: GW + 'filter/InternalPathBlockFilter.java',
    from: '@Order\\(Ordered.HIGHEST_PRECEDENCE\\)', to: 'return INTERNAL_SEGMENT.matcher',
    highlight: ['INTERNAL_SEGMENT', 'HttpStatus.NOT_FOUND'],
    notes: [
      'Runs before every other filter',
      'Any path containing an /internal segment gets 404',
      'Internal APIs are for service-to-service calls only',
    ],
    narration:
      "Services expose some internal endpoints just for each other, like the one Treasury uses to mark an expense as " +
      "paid. Those must never be reachable from outside. InternalPathBlockFilter runs before everything else, and if any " +
      "segment of the path is the word internal, in any letter case, it returns 404. From the outside, those endpoints " +
      "simply do not exist.",
  },
  {
    chapter: 4, kind: 'bullets',
    title: 'Other gateway pieces',
    bullets: [
      'Filter order: internal block, then CORS, then JWT check',
      'CorsConfiguration: allows the frontend origin to call the API',
      'OpenApiAggregationConfiguration: one Swagger UI for all services at /swagger-ui.html',
      'Gateway tests: routing, filters and the internal-path block',
    ],
    narration:
      "A few more gateway pieces. The filters run in a fixed order: first the internal path block, then CORS, then the " +
      "JWT check. Running the internal block first means even a request with a valid token can't reach an internal " +
      "endpoint. The CORS configuration lets the frontend call the API from the browser. And the OpenAPI aggregation " +
      "combines every service's API docs into one Swagger page on the gateway.",
  },

  // ───────────────────────── 5. Identity
  {
    chapter: 5, kind: 'code', lang: 'java',
    title: 'Role enum',
    file: ID + 'entity/Role.java',
    from: 'public enum Role', to: 'throw new IllegalArgumentException\\("Unknown role',
    highlight: ['ADMIN,', 'PRESIDENT,', 'FINANCE_HEAD,', 'OPERATIONS_HEAD,', 'ASSOCIATE;'],
    notes: [
      'ADMIN manages officer accounts',
      'PRESIDENT owns events and budgets',
      'FINANCE_HEAD releases money',
      'OPERATIONS_HEAD approves event expenses',
      'ASSOCIATE drafts and submits expenses',
    ],
    narration:
      "Now the Identity service, which handles accounts and logins. Everything starts with these five roles. Admin manages " +
      "officer accounts. President owns events and budgets. Finance Head releases money. Operations Head approves event " +
      "expenses. And Associate is the regular member who drafts and submits expenses. The from method converts text into " +
      "a role, and accepts values with or without the ROLE underscore prefix.",
  },
  {
    chapter: 5, kind: 'code', lang: 'java',
    title: 'AuthService.register',
    file: ID + 'service/AuthService.java',
    from: 'public LoginResponseDTO register', to: 'return issueToken\\(officerRepository.save\\(officer\\)\\);',
    highlight: ['existsByUsernameIgnoreCase', 'passwordEncoder.encode', 'Role.ASSOCIATE'],
    notes: [
      'Username and email are trimmed and lowercased',
      'Duplicates are rejected',
      'Password is hashed, never stored as plain text',
      'Self-registration always creates an ASSOCIATE',
    ],
    narration:
      "register creates a new account. It trims and lowercases the username and email, then rejects them if they are " +
      "already taken. The password is hashed with the password encoder, so the plain text is never stored. Notice that " +
      "anyone who registers themselves becomes an Associate. Higher roles can only be given by an Admin. The method then " +
      "issues a token right away, so the new member is logged in.",
  },
  {
    chapter: 5, kind: 'code', lang: 'java',
    title: 'AuthService.login',
    file: ID + 'service/AuthService.java',
    from: 'public LoginResponseDTO login', to: 'return issueToken\\(officer\\);',
    highlight: ['Invalid username or password', 'isEnabled()'],
    notes: [
      'Same message for a wrong username or a wrong password',
      'Deactivated accounts cannot log in',
      'issueToken returns the JWT, its lifetime and the officer',
    ],
    narration:
      "login loads the officer and compares the password against the stored hash. Look at the error message: it is the " +
      "same, invalid username or password, whether the username doesn't exist or the password is wrong. That way an " +
      "attacker can't use the login form to find out which usernames exist. Deactivated accounts are refused. On success, " +
      "issueToken returns the JWT, its lifetime and the officer's details.",
  },
  {
    chapter: 5, kind: 'code', lang: 'java',
    title: 'OfficerService.changeRole and setActive',
    file: ID + 'service/OfficerService.java',
    from: 'public OfficerDTO changeRole', to: 'return OfficerDTO.from\\(officerRepository.save\\(target\\)\\);\\s*$', toNth: 2,
    highlight: ['You cannot remove your own admin role', 'At least one active admin must remain'],
    notes: [
      'An admin cannot demote themselves',
      'The last active admin cannot be removed',
      'Changing to the same value does nothing',
    ],
    narration:
      "OfficerService is what the Admin page uses. Along with list, which searches and filters officers, and create, the " +
      "two most interesting methods are changeRole and setActive. Both protect the system from being locked out. An admin " +
      "cannot remove their own admin role or deactivate themselves, and the last active admin can never be demoted or " +
      "deactivated. Without those rules, one wrong click could leave nobody able to manage accounts.",
  },
  {
    chapter: 5, kind: 'code', lang: 'java',
    title: 'Creating the first admin',
    file: ID + 'config/IdentityBootstrapConfiguration.java',
    from: 'static boolean bootstrap', to: 'return true;',
    highlight: ['countByRoleAndActiveTrue(Role.ADMIN) > 0', 'Role.ADMIN);'],
    notes: [
      'Runs once when the service starts',
      'Skipped if an active admin already exists',
      'Credentials come from configuration, not code',
    ],
    narration:
      "There is a chicken-and-egg problem: you need an admin to create officers, but a fresh database has no admin. " +
      "This bootstrap method solves it. When Identity starts, it checks whether an active admin exists. If not, it " +
      "creates one from the username and password in the configuration. If an admin already exists, or the password is " +
      "blank, it skips safely and logs why.",
  },
  {
    chapter: 5, kind: 'bullets',
    title: 'Identity endpoints',
    bullets: [
      'POST /auth/register and /auth/login (public)',
      'GET /auth/me and /officers/me: the current officer',
      '/admin/officers: list, get, create, change role, change status (ADMIN only)',
      'GET /internal/officers/{username}: used by the Expense service',
      'CustomUserDetailsService: loads officers for Spring Security',
    ],
    narration:
      "Here are Identity's endpoints. Register and login are public. Auth me and officers me return the current officer. " +
      "Everything under admin officers requires the Admin role. And there's one internal endpoint, which the Expense " +
      "service uses to check that an officer is still active and still has the role in their token. We'll see why that " +
      "matters in the Expense chapter.",
  },

  // ───────────────────────── 6. Event
  {
    chapter: 6, kind: 'bullets',
    title: 'Event service overview',
    bullets: [
      'Event entity: name, description, location, date, planned budget',
      'GET /events and /events/{id}: any logged-in officer',
      'POST, PUT, DELETE /events: PRESIDENT or ADMIN only',
      'GET /internal/events/{id}: budget lookup for other services',
      'EventService methods: list, get, getBudget, create, update, delete',
    ],
    narration:
      "The Event service stores events and their planned budgets. Each event has a name, description, location, date and " +
      "planned budget. Any logged-in officer can view events, but only the President or an Admin can create, edit or " +
      "delete them. EventService has six methods. list, get and getBudget are simple reads, and create saves a new event. " +
      "The interesting logic is in update and delete, because they depend on the Expense service.",
  },
  {
    chapter: 6, kind: 'code', lang: 'java',
    title: 'EventService.update',
    file: EV + 'service/EventService.java',
    from: 'public EventDTO update', to: 'return EventDTO.from\\(repository.save\\(event\\)\\);',
    highlight: ['compareTo(previous) < 0', 'getReservedAmount(id)', 'cannot be lower than the amount reserved'],
    notes: [
      'Raising the budget: always allowed',
      'Lowering it: asks Expense how much is already reserved',
      'Budget can never drop below what expenses have reserved',
    ],
    narration:
      "update has one important rule. If the President raises the budget, that is always fine. But if they lower it, the " +
      "service first asks the Expense service how much money is already reserved by expenses for this event. The new " +
      "budget cannot go below that amount. Otherwise, the event could end up with more approved expenses than budget.",
  },
  {
    chapter: 6, kind: 'code', lang: 'java',
    title: 'EventService.delete and the Expense fallback',
    file: EV + 'service/EventService.java',
    from: 'public void delete', to: 'repository.delete\\(event\\);',
    highlight: ['hasExpenses(id)', '!Boolean.FALSE.equals(exists)'],
    extra: {
      file: EV + 'client/ExpenseClientFallbackFactory.java',
      from: 'public ExpenseClient create', to: 'event was not deleted',
      highlight: ['ServiceUnavailableException'],
    },
    notes: [
      'An event with expenses cannot be deleted',
      'If Expense is down, the fallback throws 503',
      'Fails safe: nothing is deleted when unsure',
    ],
    narration:
      "delete follows the same idea. An event that already has expense requests cannot be deleted. The check is written " +
      "as not Boolean dot FALSE, so only a definite no from the Expense service allows the delete. And if the Expense " +
      "service is down, the Feign fallback factory, shown below, throws a Service Unavailable error. So when the service " +
      "can't be sure, it refuses rather than deleting something it shouldn't.",
  },

  // ───────────────────────── 7. Expense
  {
    chapter: 7, kind: 'diagram', diagram: 'approval',
    title: 'Expense lifecycle',
    narration:
      "The Expense service is the heart of the workflow, so let's look at the lifecycle first. An expense starts as a " +
      "draft. When submitted, it waits for the Finance Head. A reimbursement only needs the Finance Head. An event " +
      "expense goes on to the Operations Head. If it is a minor expense, under five thousand pesos, it is then approved. " +
      "A major expense needs the President as well. Any rejection ends the request. Once approved, Treasury can pay it, " +
      "and it becomes disbursed.",
  },
  {
    chapter: 7, kind: 'code', lang: 'java',
    title: 'ExpenseService.createDraft',
    file: EX + 'service/ExpenseService.java',
    from: 'public ExpenseResponseDTO createDraft', to: 'return ExpenseResponseDTO.from\\(expenses.save\\(e\\)\\);',
    highlight: ['officers.requireActive', 'apply(e, dto)'],
    notes: [
      'Only an active ASSOCIATE can create a draft',
      'Requester details come from the token, not the request body',
      'apply() copies the fields and checks the budget',
    ],
    narration:
      "createDraft is where an expense begins. First, requireActive confirms the caller is an active Associate. The " +
      "requester's ID and username are taken from the token, not from the request body, so nobody can file an expense " +
      "under someone else's name. Then apply copies the fields in and runs the budget check. updateDraft and deleteDraft " +
      "work the same way, and both only allow changes while the expense is still a draft.",
  },
  {
    chapter: 7, kind: 'code', lang: 'java',
    title: 'setStages and reserve',
    file: EX + 'service/ExpenseService.java',
    from: 'private void setStages', to: 'Expense exceeds event remaining budget',
    highlight: ['threshold.classify', 'NOT_REQUIRED', 'budgets.lock(eventId)', 'remaining'],
    extra: {
      file: EX + 'service/ExpenseThreshold.java',
      from: 'public ExpenseLevel classify', to: 'ExpenseLevel.MAJOR;',
      highlight: ['majorThreshold'],
    },
    notes: [
      'setStages decides which approvals are needed',
      'classify: under 5000 is MINOR, 5000 or more is MAJOR',
      'reserve: amount must fit in the remaining budget',
    ],
    narration:
      "Two helpers do the setup. setStages decides which approvals are required. Finance is always required, Operations " +
      "only for event expenses, and the President only for major ones. ExpenseThreshold dot classify, shown at the bottom, " +
      "makes that call: below five thousand is minor, five thousand or more is major. reserve checks the budget. It " +
      "locks the event, subtracts what other expenses have already reserved, and rejects the amount if it doesn't fit.",
  },
  {
    chapter: 7, kind: 'code', lang: 'java',
    title: 'EventBudgetGuard.lock',
    file: EX + 'service/EventBudgetGuard.java',
    from: 'public void lock', to: 'Missing budget lock row',
    highlight: ['PROPAGATION_REQUIRES_NEW', 'saveAndFlush', 'lockByEventId'],
    notes: [
      'One lock row per event in the expense database',
      'Created in its own transaction if missing',
      'SELECT ... FOR UPDATE makes budget checks run one at a time',
      'Prevents two expenses from overspending together',
    ],
    narration:
      "Why lock? Imagine two Associates submit expenses for the same event at the same moment. Each check might see enough " +
      "budget left, and together they would overspend. EventBudgetGuard prevents that. It keeps one lock row per event. If " +
      "the row doesn't exist yet, it creates it in a separate transaction, then locks it with a select for update. Budget " +
      "checks for the same event now happen one at a time.",
  },
  {
    chapter: 7, kind: 'code', lang: 'java',
    title: 'ExpenseService.submit',
    file: EX + 'service/ExpenseService.java',
    from: 'public ExpenseResponseDTO submit', to: 'return ExpenseResponseDTO.from\\(e\\);',
    highlight: ['reserve(e.eventId, e.amount, e.id)', 'PENDING_FINANCE_APPROVAL'],
    notes: [
      'Only drafts can be submitted',
      'Budget is checked again at submit time',
      'Status moves to PENDING_FINANCE_APPROVAL',
    ],
    narration:
      "submit sends the draft for approval. It only works on drafts, and for event expenses it checks the budget again, " +
      "because the remaining budget may have changed since the draft was saved. Then it recalculates the approval stages " +
      "and moves the status to pending finance approval.",
  },
  {
    chapter: 7, kind: 'code', lang: 'java',
    title: 'ExpenseService.decide: the guards',
    file: EX + 'service/ExpenseService.java',
    from: 'public ExpenseResponseDTO decide', to: 'LocalDateTime now = LocalDateTime.now\\(\\);',
    highlight: ['lockById(id)', 'Self-approval is not allowed', 'officers.requireActive'],
    notes: [
      'Row is locked so two approvers cannot race',
      'Nobody can approve their own request',
      'Role is re-checked against Identity',
      'Rejected or paid requests are final',
    ],
    narration:
      "decide handles every approval and rejection. Before anything else, it runs several checks. It locks the expense row " +
      "so two approvers can't act on it at the same time. It blocks self-approval, so you can never approve your own " +
      "request. It re-checks the officer's role with Identity. And it refuses to change a request that has already been " +
      "rejected or paid.",
  },
  {
    chapter: 7, kind: 'code', lang: 'java',
    title: 'ExpenseService.decide: the stages',
    file: EX + 'service/ExpenseService.java',
    from: 'switch \\(caller.role\\(\\)\\)', to: '"Decision is not allowed at the current approval stage"\\);\\s*$',
    highlight: ['ExpenseType.REIMBURSEMENT', 'ExpenseLevel.MAJOR', 'PENDING_PRESIDENT_APPROVAL'],
    notes: [
      'The switch on the caller\'s role picks the stage',
      'checkStage makes sure it is that stage\'s turn',
      'Records who decided, when, and their comment',
    ],
    narration:
      "Then a switch on the caller's role handles their stage. For the Finance Head, a rejection ends the request, a " +
      "reimbursement becomes approved, and an event expense moves to the Operations Head. For the Operations Head, a major " +
      "expense goes to the President, and a minor one is approved. The President makes the final call. Each stage records " +
      "who decided, when, and their comment, which gives a full audit trail.",
  },
  {
    chapter: 7, kind: 'code', lang: 'java',
    title: 'OfficerDirectory.requireActive',
    file: EX + 'service/OfficerDirectory.java',
    from: 'public String requireActive', to: 'return officer.fullName\\(\\)',
    highlight: ['identity.getOfficer', '!officer.active()'],
    notes: [
      'A token can stay valid for hours after a role change',
      'This asks Identity for the officer\'s current state',
      'Deactivated or re-assigned officers are blocked right away',
    ],
    narration:
      "Why re-check the role? A token is valid for up to eight hours. If an Admin demotes or deactivates someone, their old " +
      "token would still say Finance Head. requireActive closes that gap. It asks Identity for the officer's current " +
      "status and role, and blocks them right away if they were deactivated or their role changed.",
  },
  {
    chapter: 7, kind: 'bullets',
    title: 'ExpenseQueryService and internal endpoints',
    bullets: [
      'search: role-aware list (Associates see only their own requests)',
      'totals / eventTotals: approved and disbursed sums for Reporting',
      'reserved / existsForEvent: used by the Event service',
      'snapshot / snapshotsByStatus: used by Treasury',
      'Internal: /disburse and /revert-disburse, called only by Treasury',
    ],
    narration:
      "ExpenseQueryService handles the read side. search returns a list based on your role, so Associates only see their " +
      "own requests and approvers see their queue. totals and eventTotals give Reporting the approved and disbursed sums. " +
      "reserved and existsForEvent answer the Event service. And snapshot gives Treasury the details of an expense before " +
      "it pays. These sit behind internal endpoints the gateway blocks.",
  },
  {
    chapter: 7, kind: 'code', lang: 'java',
    title: 'DisbursementService.disburse',
    file: EX + 'service/DisbursementService.java',
    from: 'public ExpenseSnapshotDTO disburse', to: 'return ExpenseSnapshotDTO.from\\(e\\);\\s*$', toNth: 2,
    highlight: ['reference.equals(e.transferReference)', 'retired.existsById', 'Transfer amount does not match', 'ExpenseStatus.DISBURSED;'],
    notes: [
      'Idempotent: the same reference twice is safe',
      'A reverted reference can never be reused',
      'Status must be APPROVED and the amount must match',
      'Budget is checked one last time',
    ],
    narration:
      "disburse is called by Treasury when it pays an expense. It is idempotent, meaning that if Treasury retries with the " +
      "same transfer reference, it just returns the same result instead of paying twice. A reference that was already " +
      "reverted can never be used again. The expense must be approved, and the amount must exactly match. Then it marks " +
      "the expense as disbursed and stores the transfer reference.",
  },
  {
    chapter: 7, kind: 'code', lang: 'java',
    title: 'DisbursementService.revert',
    file: EX + 'service/DisbursementService.java',
    from: 'public ExpenseSnapshotDTO revert', to: 'return ExpenseSnapshotDTO.from\\(e\\);',
    highlight: ['ExpenseStatus.APPROVED;', 'new RetiredTransfer(reference)'],
    notes: [
      'Undo step used when a payment fails',
      'Puts the expense back to APPROVED',
      'Retires the reference so a late retry cannot re-apply it',
    ],
    narration:
      "revert is the undo button. If a payment fails partway through, Treasury calls this. If the expense was disbursed with " +
      "this reference, it goes back to approved. Either way, the reference is saved as retired. That covers a tricky case: " +
      "if the original disburse call arrives late, after the revert, it will be rejected instead of marking the expense " +
      "as paid again.",
  },

  // ───────────────────────── 8. Treasury
  {
    chapter: 8, kind: 'diagram', diagram: 'saga',
    title: 'The disbursement saga',
    narration:
      "Paying an expense touches two services, each with its own database, so we can't use one database transaction. " +
      "Instead, Treasury runs a saga, which is a series of local steps with an undo step if something fails. Step one: " +
      "reserve the funds and record a pending transfer. Step two: ask Expense to mark the expense as disbursed. If that " +
      "works, step three marks the transfer as completed. If it fails, Treasury compensates: it reverts the expense, " +
      "refunds the balance, and marks the transfer as failed.",
  },
  {
    chapter: 8, kind: 'code', lang: 'java',
    title: 'DisbursementSaga.disburse',
    file: TR + 'service/DisbursementSaga.java',
    from: 'public TransferRecordDTO disburse', to: 'return TransferRecordDTO.from\\(completed\\);',
    highlight: ['reserveFunds(expense, actor)', 'markDisbursed(expenseId, command)', 'compensate(', 'completeTransfer'],
    notes: [
      'Only the Finance Head can pay',
      'Step 1: reserveFunds (local transaction)',
      'Step 2: markDisbursed (remote call to Expense)',
      'Step 3: completeTransfer, or compensate on failure',
    ],
    narration:
      "Here is the saga in code. Only the Finance Head may pay. It fetches the expense snapshot from Expense, then calls " +
      "reserveFunds, which is step one. Then it calls markDisbursed on the Expense service, which is step two. If that " +
      "throws any exception, compensate runs. Otherwise completeTransfer finishes step three. Notice that the remote call " +
      "happens between two separate local transactions, so the treasury account is never locked while waiting on the network.",
  },
  {
    chapter: 8, kind: 'code', lang: 'java',
    title: 'TransferService.reserveFunds',
    file: TR + 'service/TransferService.java',
    from: 'public TransferRecord reserveFunds', to: 'return saved;',
    highlight: ['lockMainAccount()', 'existsByExpenseIdAndStatusIn', 'account.debit'],
    notes: [
      'Expense must be APPROVED with a positive amount',
      'Locks the treasury account row',
      'Blocks paying the same expense twice',
      'Debits the balance and saves a PENDING transfer',
    ],
    narration:
      "reserveFunds is step one. It checks the expense is approved and has a positive amount. It locks the treasury account " +
      "row, so two payments can't change the balance at the same time. It makes sure there is no pending or completed " +
      "transfer for this expense already, which prevents double payment. Then it debits the balance and saves a new " +
      "transfer record, which starts as pending.",
  },
  {
    chapter: 8, kind: 'code', lang: 'java',
    title: 'DisbursementSaga.compensate',
    file: TR + 'service/DisbursementSaga.java',
    from: 'private DisbursementFailedException compensate', to: 'return new DisbursementFailedException',
    highlight: ['tryRevert(expenseId, command)', 'compensateTransfer', 'HttpStatus.CONFLICT', 'HttpStatus.SERVICE_UNAVAILABLE'],
    notes: [
      'First tries to revert the expense (best effort)',
      'Then refunds the balance and marks the transfer FAILED',
      '409 if Expense said no, 503 if it could not be reached',
    ],
    narration:
      "compensate is the undo path. First it tries to revert the expense on the Expense service. That's best effort, since " +
      "Expense might be the thing that's down. Then compensateTransfer refunds the balance and marks the transfer as failed. " +
      "If Expense rejected the request, the Finance Head gets a 409 conflict. If Expense couldn't be reached, they get a " +
      "503. Either way, the message says the balance was restored.",
  },
  {
    chapter: 8, kind: 'code', lang: 'java',
    title: 'completeTransfer and compensateTransfer',
    file: TR + 'service/TransferService.java',
    from: 'public TransferRecord completeTransfer', to: 'return transfer;\\s*$', toNth: 3,
    highlight: ['markCompleted', 'account.credit', 'markFailed'],
    notes: [
      'Both lock the transfer row first',
      'A FAILED transfer can never be completed',
      'A COMPLETED transfer can never be refunded',
      'Compensating twice is harmless',
    ],
    narration:
      "These two methods end the saga, and they guard against each other. A failed transfer can never be completed, and a " +
      "completed transfer can never be refunded. compensateTransfer locks the account, credits the amount back, and marks " +
      "the transfer as failed. If it's called twice, the second call does nothing, so retries are safe.",
  },
  {
    chapter: 8, kind: 'code', lang: 'java',
    title: 'PendingTransferReconciler',
    file: TR + 'service/PendingTransferReconciler.java',
    from: 'public int reconcile', to: 'Reconciler completed transfer',
    highlight: ['findStalePendingTransfers', 'findTransfersAwaitingRevert', 'isDisbursedBy'],
    notes: [
      'Runs every minute in the background',
      'Stale PENDING: completes it or refunds it',
      'FAILED with revert pending: retries the revert',
      'Leaves rows alone while Expense is still down',
    ],
    narration:
      "What if Treasury crashes in the middle of a saga? A transfer could stay pending forever. The reconciler fixes that. " +
      "Every minute it looks for pending transfers that are too old. For each one, it asks Expense what really happened. " +
      "If Expense says the expense was disbursed with this reference, the transfer is completed. Otherwise it is refunded. " +
      "It also retries any expense reverts that couldn't be confirmed earlier.",
  },
  {
    chapter: 8, kind: 'code', lang: 'java',
    title: 'TransferService.getTransfer',
    file: TR + 'service/TransferService.java',
    from: 'public TransferRecordDTO getTransfer', to: 'return TransferRecordDTO.from\\(transfer\\);',
    highlight: ['privileged', 'recipient', 'You can only view transfers paid to you'],
    notes: [
      'Finance Head, President and Admin see every transfer',
      'Anyone else only sees transfers paid to them',
      'Checked against the officer ID in the token',
    ],
    narration:
      "The read side of Treasury also checks permissions. getTransfer lets the Finance Head, President and Admin view any " +
      "transfer. Anyone else can only see a transfer if they were the one who got paid, which is checked against the " +
      "officer ID in their token. That powers the personal transfer history page for Associates.",
  },
  {
    chapter: 8, kind: 'bullets',
    title: 'Treasury endpoints and queries',
    bullets: [
      'GET /treasury: balance (Finance Head, President, Admin)',
      'GET /treasury/disbursable: approved expenses not yet being paid (Finance Head)',
      'POST /transfers: run the saga (Finance Head)',
      'GET /transfers, /transfers/me, /transfers/{reference}: the ledger',
      'GET /internal/treasury/aggregate: totals per event for Reporting',
      'Bootstrap: Main Treasury account, opening balance PHP 100,000',
    ],
    narration:
      "To finish Treasury, here are its endpoints. The disbursable queue lists approved expenses, minus any that are already " +
      "being paid. Posting to transfers runs the saga. There are ledger views for officers and a personal view for members. " +
      "The aggregate endpoint gives Reporting the balance and the total paid per event. On first start, a bootstrap " +
      "creates the main treasury account with an opening balance of one hundred thousand pesos.",
  },

  // ───────────────────────── 9. Reporting
  {
    chapter: 9, kind: 'diagram', diagram: 'reporting',
    title: 'How a report is built',
    narration:
      "The Reporting service doesn't own any financial data. It reads it. For a report, it gets the events and budgets " +
      "from Event, the approved but unpaid amounts from Expense, and the balance and payments from Treasury. It combines " +
      "them by event ID. Every complete report is saved as a snapshot in its own database. If a source goes down, it " +
      "serves the last saved snapshot, clearly marked as stale.",
  },
  {
    chapter: 9, kind: 'code', lang: 'java',
    title: 'ReportService.getSummary',
    file: RP + 'service/ReportService.java',
    from: 'public FinancialSummaryDTO getSummary', to: 'return report;',
    highlight: ['getEvents()', 'expenseClient.getAggregate()', 'getTreasury()', 'asStale', 'snapshots.save'],
    notes: [
      'Gathers data from all three services',
      'On success: saves a snapshot, returns fresh data',
      'On outage: returns the latest snapshot, marked stale',
      'No snapshot yet: returns 503',
    ],
    narration:
      "getSummary builds the organization-wide report. It loads all events, the expense totals and the treasury totals, " +
      "then builds one row per event with planned, reserved and disbursed amounts. If everything succeeds, it saves a " +
      "snapshot and returns the fresh report. If any source is unavailable, the catch block loads the latest snapshot and " +
      "marks it as stale. If there's no snapshot yet, the original 503 error is returned. getEventReport works the same " +
      "way for a single event.",
  },
  {
    chapter: 9, kind: 'code', lang: 'java',
    title: 'Validating upstream data',
    file: RP + 'service/ReportService.java',
    from: 'private static BigDecimal approvedUnpaid', to: 'return treasury;',
    highlight: ['approved.compareTo(disbursed) >= 0', 'matches("[A-Z]{3}")'],
    extra: {
      file: RP + 'service/ReportService.java',
      from: 'private static void requireComplete', to: 'did not return complete report data',
      highlight: ['ServiceUnavailableException'],
    },
    notes: [
      'Reserved = approved minus disbursed, never negative',
      'Amounts must be present and non-negative',
      'Currency must be a 3-letter code',
      'Any bad data counts as an outage, so no wrong totals are shown',
    ],
    narration:
      "Reporting is also strict about the data it receives. Reserved money is approved minus disbursed, and that can never " +
      "be negative. Amounts must exist and can't be below zero, and the currency must be a three-letter code. If anything " +
      "looks wrong or incomplete, requireComplete throws a Service Unavailable error. That way the service falls back to " +
      "the last good snapshot instead of showing a report with wrong numbers.",
  },
  {
    chapter: 9, kind: 'code', lang: 'java',
    title: 'SnapshotService',
    file: RP + 'service/SnapshotService.java',
    from: 'public class SnapshotService', to: 'readValue\\(snapshot.getPayload\\(\\), reportClass\\)\\);',
    highlight: ['writeValueAsString(report)', 'findFirstByReportTypeAndEventIdOrderByGeneratedAtDescIdDesc'],
    notes: [
      'save: stores the whole report as JSON',
      'latest: newest snapshot for that report type and event',
      'Stored in the reporting schema only',
    ],
    narration:
      "SnapshotService has just two methods. save turns the whole report into JSON and stores it with its type, event ID " +
      "and generation time. latest finds the newest snapshot for that report and turns it back into an object. The " +
      "snapshots live in Reporting's own schema, so it never needs access to another service's database.",
  },
  {
    chapter: 9, kind: 'code', lang: 'java',
    title: 'Feign fallback in Reporting',
    file: RP + 'client/ExpenseClientFallbackFactory.java',
    from: 'public class ExpenseClientFallbackFactory', to: '^}',
    highlight: ['UpstreamFailure.translate'],
    notes: [
      'Called when the circuit breaker is open or the call fails',
      'UpstreamFailure.translate: outage becomes 503, a 4xx stays a 4xx',
      'Event and Treasury clients follow the same pattern',
    ],
    narration:
      "Each client in Reporting has a fallback factory like this one. When a call to Expense fails, or the circuit breaker " +
      "is open, the fallback runs. UpstreamFailure dot translate decides what kind of failure it was. A real outage " +
      "becomes a Service Unavailable error, which triggers the snapshot fallback we just saw. A 4xx stays a client error. " +
      "The Event and Treasury clients follow the same pattern.",
  },

  // ───────────────────────── 10. Frontend
  {
    chapter: 10, kind: 'bullets',
    title: 'Frontend stack',
    bullets: [
      'React 18 + TypeScript, built with Vite',
      'React Router 6 for pages, TanStack Query for server data',
      'Axios client in src/api/, one module per service',
      'Tailwind CSS for styling',
      'Vitest + Testing Library: 163 tests',
      'In production, nginx serves the build and forwards /api to the gateway',
    ],
    narration:
      "Now the frontend. It's a React 18 app written in TypeScript and built with Vite. React Router handles pages, and " +
      "TanStack Query fetches and caches data from the API. Each backend service has its own API module in the source " +
      "api folder. Styling uses Tailwind, and tests run with Vitest. In production, nginx serves the built files and " +
      "forwards API calls to the gateway.",
  },
  {
    chapter: 10, kind: 'code', lang: 'ts',
    title: 'api/client.ts',
    file: 'frontend/src/api/client.ts',
    from: 'const apiClient = axios.create', to: '^\\);',
    highlight: ['config.headers.Authorization', 'status === 401', 'UNAUTHORIZED_EVENT'],
    notes: [
      'Base URL: /api/v1 on the gateway',
      'Adds the saved token to every request',
      'On a 401: clears the token and signals a logout',
    ],
    narration:
      "client dot ts is the single Axios instance every API module uses. A request interceptor reads the token from local " +
      "storage and adds it as a Bearer header. A response interceptor watches for 401 responses. If the token expired, it " +
      "removes it and fires an unauthorized event, which the auth context listens for to log the user out. Login and " +
      "register are excluded, since a 401 there just means wrong credentials.",
  },
  {
    chapter: 10, kind: 'code', lang: 'ts',
    title: 'ProtectedRoute',
    file: 'frontend/src/auth/ProtectedRoute.tsx',
    from: 'export default function ProtectedRoute', to: 'return <>\\{children\\}</>;',
    highlight: ['Navigate to="/login"', 'roles.includes(officer.role)', 'Access denied'],
    notes: [
      'Not logged in: redirect to /login, remembering the page',
      'Wrong role: show "Access denied"',
      'The server still enforces every rule',
    ],
    narration:
      "ProtectedRoute wraps every private page. While the session is being checked, it shows a short message. If you're " +
      "not logged in, it redirects to the login page and remembers where you were going. If the page needs certain roles " +
      "and yours isn't one of them, you see an access denied message. This is just for a better experience. The backend " +
      "still enforces every permission.",
  },
  {
    chapter: 10, kind: 'code', lang: 'ts',
    title: 'Routes by role (App.tsx)',
    file: 'frontend/src/App.tsx',
    from: '<Route path="/events" element', to: 'REPORT_READ_ROLES',
    highlight: ["roles={['PRESIDENT', 'ADMIN']}", "roles={['ASSOCIATE']}", "'OPERATIONS_HEAD'", 'TREASURY_READ_ROLES', 'REPORT_READ_ROLES'],
    notes: [
      'Events: everyone can view, President and Admin can edit',
      'Expenses: Associates',
      'Approvals: Finance Head, Operations Head, President',
      'Treasury and Reports: Finance Head, President, Admin',
    ],
    narration:
      "In App dot tsx, each route lists which roles can open it, and these match the backend rules. Everyone can view " +
      "events, but only the President and Admin can create or edit them. My Expenses is for Associates. The approval queue " +
      "is for the three approver roles. Treasury and Reports are for the Finance Head, President and Admin. And every " +
      "officer can see their own transfer history.",
  },
  {
    chapter: 10, kind: 'bullets',
    title: 'Page tour',
    bullets: [
      'LoginPage / RegisterPage: get a token, new members become Associates',
      'EventsPage / EventFormPage: list, create and edit events',
      'MyExpensesPage / ExpenseFormPage / ExpenseDetailPage: draft, submit, track',
      'ApprovalQueuePage: approve or reject with a comment',
      'TreasuryPage / TransferHistoryPage: pay and review transfers',
      'ReportsDashboardPage: summary and event report',
      'OfficerManagementPage: admin tools for accounts and roles',
    ],
    narration:
      "Here's a quick tour of the pages. Login and register get you a token. The events pages list and edit events. The " +
      "expense pages let an Associate draft, submit and track a request. The approval queue lets approvers approve or reject " +
      "with a comment. The treasury pages handle payment and transfer history. The reports dashboard shows the financial " +
      "summary. And officer management gives Admins their account tools.",
  },
  {
    chapter: 10, kind: 'code', lang: 'ts',
    title: 'TreasuryPage: the disburse mutation',
    file: 'frontend/src/pages/treasury/TreasuryPage.tsx',
    from: 'const disburse = useMutation', to: '^  \\}\\);',
    highlight: ['disburseExpense(expense.id)', "invalidateQueries({ queryKey: ['treasury'] })"],
    notes: [
      'Calls POST /transfers through treasuryApi',
      'Shows the transfer on success, a clear error on failure',
      'Always refreshes, since a failed saga still adds a FAILED row',
    ],
    narration:
      "Here's how the Treasury page pays an expense. The disburse mutation calls the disburse function, which posts to " +
      "the transfers endpoint. On success it shows the new transfer, and on error a readable message. In both cases it " +
      "refreshes the treasury data. That matters, because even a failed payment adds a failed row to the ledger, and the " +
      "balance should show it was restored.",
  },
  {
    chapter: 10, kind: 'code', lang: 'ts',
    title: 'StaleBanner',
    file: 'frontend/src/components/StaleBanner.tsx',
    from: 'export default function StaleBanner', to: '^}',
    highlight: ['if (!stale)', 'Showing the last saved report'],
    notes: [
      'Hidden when the report is fresh',
      'Shown when Reporting returns a stale snapshot',
      'Displays when the saved figures were generated',
    ],
    narration:
      "Finally, StaleBanner. This is where the reporting fallback becomes visible to the user. If the report is fresh, it " +
      "shows nothing. If Reporting returned a saved snapshot, the dashboard shows this amber banner saying a source is " +
      "unavailable, along with the exact time those figures were generated. Users always know whether they're looking at " +
      "live numbers.",
  },

  // ───────────────────────── 11. End to end + testing
  {
    chapter: 12, kind: 'diagram', diagram: 'e2e',
    title: 'One expense, end to end',
    narration:
      "Let's put it all together with one expense. The President creates an event with a budget. An Associate drafts an " +
      "expense, and the budget guard reserves room for it. The Finance Head, Operations Head and, if it's major, the " +
      "President approve it. The Finance Head pays it through the saga, which debits the treasury and marks the expense " +
      "disbursed. And the report now shows the money as disbursed for that event. Every step goes through the gateway " +
      "with a token.",
  },
  {
    chapter: 12, kind: 'bullets',
    title: 'How the code is tested',
    bullets: [
      'Unit tests: services and entities with mocked dependencies',
      'Web slice tests: controllers, security rules and JSON responses',
      'Repository tests: queries and locking',
      'WireMock tests: Feign clients against fake services',
      'Integration tests: full workflows such as expense approval',
      'Frontend: Vitest + Testing Library for API modules, auth and pages',
    ],
    narration:
      "The code is tested at several levels. Unit tests cover services and entities, with their dependencies mocked. Web " +
      "slice tests check each controller's security rules and JSON responses. Repository tests check queries and locks. " +
      "WireMock tests run the Feign clients against fake services, including failures. Integration tests run whole " +
      "workflows, like the full expense approval. On the frontend, Vitest covers the API modules, auth and every page.",
  },
  {
    chapter: 12, kind: 'stats',
    title: 'Verification results',
    stats: [
      ['668', 'backend tests passing (mvnw verify)'],
      ['163', 'frontend tests passing'],
      ['28', 'Postman assertions: gateway and payment'],
      ['6', 'Postman assertions: Expense outage'],
    ],
    narration:
      "And here are the results from the last full verification, on November 29. All six hundred sixty-eight backend tests passed, and " +
      "the frontend passed one hundred sixty-three tests and built for production. The Postman collection checked the gateway and a real " +
      "payment with twenty-eight assertions. Six more assertions covered an Expense outage, confirming that the report falls " +
      "back to the saved snapshot, payment returns 503, and the treasury balance does not change.",
  },
  {
    chapter: 12, kind: 'title',
    title: 'Thank you',
    subtitle: 'Orgwise: Identity · Event · Expense · Treasury · Reporting',
    narration:
      "That's the Orgwise codebase: five services, each owning its own data, connected through a gateway, with sagas, " +
      "circuit breakers and snapshots keeping the money correct even when something goes down. Thanks for watching.",
  },
];

module.exports = { CHAPTERS, SCENES };
