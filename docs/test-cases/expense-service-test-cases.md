# expense-service test cases

## Latest verified run

* Backend (JUnit, H2): **241 of 241 passed.** Line coverage 100.0% (324/324), branch coverage 96.0% (143/149).
* Frontend (Vitest, expense files): **58 of 58 passed.**
* Run with `./mvnw -pl expense-service -am verify` and `cd frontend && npm test`.

## Three-case method coverage matrix

95 methods and components, each with three distinct test runs. `#n` is the n-th input of a parameterized test. One test run may appear under several methods when it exercises each of them.
Not listed: constructors that only store collaborators, the empty constructors JPA requires, generated record accessors and enum methods, and inline callbacks. Behaviour inherited from orgwise-common is tested in that module.

### Application and configuration

| Method | Input/setup → expected result | Automated coverage |
|---|---|---|
| ExpenseServiceApplication.main | 1. argument `--a=1` → passed to SpringApplication unchanged;<br>2. argument `--b=2` → passed to SpringApplication unchanged;<br>3. argument `--c=3` → passed to SpringApplication unchanged | 1. ConfigurationTest.mainStartsTheApplication#1;<br>2. ConfigurationTest.mainStartsTheApplication#2;<br>3. ConfigurationTest.mainStartsTheApplication#3 |
| OpenApiConfiguration.expenseOpenApi | 1. build → bearer scheme and service title;<br>2. security list → one global bearer requirement;<br>3. build twice → JWT format, separate objects | 1. ConfigurationTest.openApiDeclaresBearerSecurity;<br>2. ConfigurationTest.openApiRequiresBearerOnEveryOperation;<br>3. ConfigurationTest.openApiDescribesAJwtAndReturnsIndependentCopies |

### Controllers (MockMvc with real security; services mocked)

| Method | Input/setup → expected result | Automated coverage |
|---|---|---|
| ExpenseController.create | 1. ASSOCIATE → 201;<br>2. FINANCE_HEAD → 403;<br>3. no token → 401 | 1. ExpenseControllerTest.endpointsEnforceRoles#1;<br>2. ExpenseControllerTest.endpointsEnforceRoles#2;<br>3. ExpenseControllerTest.endpointsEnforceRoles#3 |
| ExpenseController.update | 1. ASSOCIATE → 200;<br>2. PRESIDENT → 403;<br>3. no token → 401 | 1. ExpenseControllerTest.endpointsEnforceRoles#4;<br>2. ExpenseControllerTest.endpointsEnforceRoles#5;<br>3. ExpenseControllerTest.endpointsEnforceRoles#6 |
| ExpenseController.delete | 1. ASSOCIATE → 200;<br>2. ADMIN → 403;<br>3. no token → 401 | 1. ExpenseControllerTest.endpointsEnforceRoles#7;<br>2. ExpenseControllerTest.endpointsEnforceRoles#8;<br>3. ExpenseControllerTest.endpointsEnforceRoles#9 |
| ExpenseController.submit | 1. ASSOCIATE → 200;<br>2. FINANCE_HEAD → 403;<br>3. no token → 401 | 1. ExpenseControllerTest.endpointsEnforceRoles#10;<br>2. ExpenseControllerTest.endpointsEnforceRoles#11;<br>3. ExpenseControllerTest.endpointsEnforceRoles#12 |
| ExpenseController.get | 1. ASSOCIATE → 200;<br>2. FINANCE_HEAD → 403;<br>3. no token → 401 | 1. ExpenseControllerTest.endpointsEnforceRoles#13;<br>2. ExpenseControllerTest.endpointsEnforceRoles#14;<br>3. ExpenseControllerTest.endpointsEnforceRoles#15 |
| ExpenseController.search | 1. ASSOCIATE → 200;<br>2. PRESIDENT → 200;<br>3. ADMIN → 403 | 1. ExpenseControllerTest.endpointsEnforceRoles#16;<br>2. ExpenseControllerTest.endpointsEnforceRoles#17;<br>3. ExpenseControllerTest.endpointsEnforceRoles#18 |
| ExpenseController.decide | 1. FINANCE_HEAD → 200;<br>2. ASSOCIATE → 403;<br>3. no token → 401 | 1. ExpenseControllerTest.endpointsEnforceRoles#20;<br>2. ExpenseControllerTest.endpointsEnforceRoles#21;<br>3. ExpenseControllerTest.endpointsEnforceRoles#22 |
| InternalExpenseController.get | 1. SERVICE → 200;<br>2. FINANCE_HEAD → 200;<br>3. ASSOCIATE → 403 | 1. InternalExpenseControllerTest.endpointsEnforceRoles#1;<br>2. InternalExpenseControllerTest.endpointsEnforceRoles#2;<br>3. InternalExpenseControllerTest.endpointsEnforceRoles#3 |
| InternalExpenseController.byStatus | 1. SERVICE → 200;<br>2. PRESIDENT → 403;<br>3. no token → 401 | 1. InternalExpenseControllerTest.endpointsEnforceRoles#4;<br>2. InternalExpenseControllerTest.endpointsEnforceRoles#5;<br>3. InternalExpenseControllerTest.endpointsEnforceRoles#6 |
| InternalExpenseController.disburse | 1. SERVICE → 200;<br>2. ASSOCIATE → 403;<br>3. no token → 401 | 1. InternalExpenseControllerTest.endpointsEnforceRoles#7;<br>2. InternalExpenseControllerTest.endpointsEnforceRoles#8;<br>3. InternalExpenseControllerTest.endpointsEnforceRoles#9 |
| InternalExpenseController.revert | 1. FINANCE_HEAD → 200;<br>2. OPERATIONS_HEAD → 403;<br>3. no token → 401 | 1. InternalExpenseControllerTest.endpointsEnforceRoles#10;<br>2. InternalExpenseControllerTest.endpointsEnforceRoles#11;<br>3. InternalExpenseControllerTest.endpointsEnforceRoles#12 |
| InternalExpenseController.reservedAmount | 1. reserved 0 → body `0`;<br>2. reserved 4000.00 → bare number;<br>3. reserved 10000.50 → bare number | 1. InternalExpenseControllerTest.answersEventServiceWithBareValues#1;<br>2. InternalExpenseControllerTest.answersEventServiceWithBareValues#2;<br>3. InternalExpenseControllerTest.answersEventServiceWithBareValues#3 |
| InternalExpenseController.exists | 1. no expenses → body `false`;<br>2. has expenses → body `true`;<br>3. has expenses, other amount → body `true` | 1. InternalExpenseControllerTest.answersEventServiceWithBareValues#1;<br>2. InternalExpenseControllerTest.answersEventServiceWithBareValues#2;<br>3. InternalExpenseControllerTest.answersEventServiceWithBareValues#3 |
| InternalExpenseController.aggregates | 1. FINANCE_HEAD → 200;<br>2. SERVICE → 200;<br>3. PRESIDENT → 403 | 1. InternalExpenseControllerTest.endpointsEnforceRoles#19;<br>2. InternalExpenseControllerTest.endpointsEnforceRoles#20;<br>3. InternalExpenseControllerTest.endpointsEnforceRoles#21 |
| InternalExpenseController.eventAggregates | 1. FINANCE_HEAD → 200;<br>2. SERVICE → 200;<br>3. ASSOCIATE → 403 | 1. InternalExpenseControllerTest.endpointsEnforceRoles#22;<br>2. InternalExpenseControllerTest.endpointsEnforceRoles#23;<br>3. InternalExpenseControllerTest.endpointsEnforceRoles#24 |

### ExpenseService

| Method | Input/setup → expected result | Automated coverage |
|---|---|---|
| createDraft | 1. event expense 4999.99 → DRAFT, MINOR;<br>2. 5000.00 → MAJOR, President pending;<br>3. 5000.01 → MAJOR | 1. ExpenseServiceTest.createDraftClassifiesEventExpense#1;<br>2. ExpenseServiceTest.createDraftClassifiesEventExpense#2;<br>3. ExpenseServiceTest.createDraftClassifiesEventExpense#3 |
| updateDraft | 1. own draft → updated, own amount excluded from reservation;<br>2. over budget → conflict, draft unchanged;<br>3. submitted request → conflict | 1. ExpenseServiceTest.updateDraftEditsAndExcludesItselfFromReservation;<br>2. ExpenseServiceTest.updateDraftLeavesEntityUnchangedWhenOverBudget;<br>3. ExpenseServiceTest.updateDraftRejectsNonDraft#1 |
| deleteDraft | 1. own draft → deleted;<br>2. approved request → conflict, kept;<br>3. another person's or missing ID → not found | 1. ExpenseServiceTest.deleteDraftRemovesOwnedDraft;<br>2. ExpenseServiceTest.deleteDraftRejectsSubmitted;<br>3. ExpenseServiceTest.deleteDraftHidesOtherPeoplesRequests |
| submit | 1. reimbursement → pending Finance only;<br>2. event budget now too small → conflict;<br>3. already submitted → conflict; missing event → bad request | 1. ExpenseServiceTest.submitReimbursementRequiresOnlyFinance;<br>2. ExpenseServiceTest.submitEventExpenseRechecksTheBudget;<br>3. ExpenseServiceTest.submitRejectsRepeatAndMissingEvent |
| getOwned | 1. own draft → returned;<br>2. own approved → returned;<br>3. own disbursed → returned | 1. ExpenseServiceTest.getOwnedReturnsOwnRequest#1;<br>2. ExpenseServiceTest.getOwnedReturnsOwnRequest#2;<br>3. ExpenseServiceTest.getOwnedReturnsOwnRequest#3 |
| decide | 1. Finance approves reimbursement → APPROVED;<br>2. Finance rejects → REJECTED;<br>3. Operations approves major → pending President | 1. ExpenseServiceTest.decideMovesThroughStages#1;<br>2. ExpenseServiceTest.decideMovesThroughStages#3;<br>3. ExpenseServiceTest.decideMovesThroughStages#5 |
| checkStage (private, through decide) | 1. earlier stage APPROVED → "already approved";<br>2. earlier stage DENIED → "already rejected";<br>3. future stage → conflict | 1. ExpenseServiceTest.decideRejectsRepeatDecision#1;<br>2. ExpenseServiceTest.decideRejectsRepeatDecision#2;<br>3. ExpenseServiceTest.decideRejectsFutureStageUnknownIdAndNonReviewerRole |
| owned (private) | 1. owner → found;<br>2. not the owner → not found;<br>3. owner deletes → found and removed | 1. ExpenseServiceTest.getOwnedReturnsOwnRequest#1;<br>2. ExpenseServiceTest.getOwnedHidesForeignRequest;<br>3. ExpenseServiceTest.deleteDraftRemovesOwnedDraft |
| apply (private) | 1. reimbursement without event → no event calls;<br>2. reimbursement with event → event must exist;<br>3. event expense without event ID → bad request | 1. ExpenseServiceTest.createDraftReimbursementNeedsOnlyFinanceAndNoEventCall;<br>2. ExpenseServiceTest.createDraftChecksThatAnOptionalLinkedEventExists;<br>3. ExpenseServiceTest.createDraftRejectsEventExpenseWithoutEventAndTokenWithoutOfficerId |
| setStages (private) | 1. reimbursement → Finance only;<br>2. minor event → no President stage;<br>3. major event → President stage | 1. ExpenseServiceTest.submitReimbursementRequiresOnlyFinance;<br>2. ExpenseServiceTest.createDraftClassifiesEventExpense#1;<br>3. ExpenseServiceTest.createDraftClassifiesEventExpense#2 |
| reserve (private) | 1. exactly remaining accepted, one cent more rejected;<br>2. event service down → nothing saved;<br>3. editing → current expense excluded | 1. ExpenseServiceTest.createDraftAllowsExactlyTheRemainingBudgetAndRejectsOneCentMore;<br>2. ExpenseServiceTest.createDraftSavesNothingWhenEventServiceIsDown;<br>3. ExpenseServiceTest.updateDraftEditsAndExcludesItselfFromReservation |
| notFound (private) | 1. get unknown → not found;<br>2. delete unknown → not found;<br>3. decide unknown ID → not found | 1. ExpenseServiceTest.getOwnedHidesForeignRequest;<br>2. ExpenseServiceTest.deleteDraftHidesOtherPeoplesRequests;<br>3. ExpenseServiceTest.decideRejectsFutureStageUnknownIdAndNonReviewerRole |
| require (private) | 1. rejected → conflict;<br>2. disbursed → conflict;<br>3. draft → conflict | 1. ExpenseServiceTest.decideRejectsWrongState#1;<br>2. ExpenseServiceTest.decideRejectsWrongState#2;<br>3. ExpenseServiceTest.decideRejectsWrongState#3 |
| allow (private) | 1. token without officer ID → forbidden;<br>2. self-approval → forbidden;<br>3. reviewer who is not the owner → allowed | 1. ExpenseServiceTest.createDraftRejectsEventExpenseWithoutEventAndTokenWithoutOfficerId;<br>2. ExpenseServiceTest.decideForbidsSelfApproval;<br>3. ExpenseServiceTest.decideMovesThroughStages#1 |
| valid (private) | 1. event expense without ID → bad request;<br>2. submit with missing event → bad request;<br>3. submit with event present → passes to budget check | 1. ExpenseServiceTest.createDraftRejectsEventExpenseWithoutEventAndTokenWithoutOfficerId;<br>2. ExpenseServiceTest.submitRejectsRepeatAndMissingEvent;<br>3. ExpenseServiceTest.submitEventExpenseRechecksTheBudget |

### DisbursementService

| Method | Input/setup → expected result | Automated coverage |
|---|---|---|
| disburse | 1. approved → DISBURSED with reference;<br>2. same reference again → no change;<br>3. reverted reference → conflict | 1. DisbursementServiceTest.disburseMarksApprovedReimbursement;<br>2. DisbursementServiceTest.disburseIsIdempotentForSameReference;<br>3. DisbursementServiceTest.disburseRejectsRetiredReference |
| revert | 1. own reference → back to APPROVED, reference retired;<br>2. other reference → no change, still retired;<br>3. repeated → no-op | 1. DisbursementServiceTest.revertUndoesItsOwnDisbursementAndRetiresReference;<br>2. DisbursementServiceTest.revertIgnoresAnotherReferenceButStillRetiresIt;<br>3. DisbursementServiceTest.revertIsANoOpWhenRepeated |
| locked (private) | 1. known ID on disburse → loaded;<br>2. known ID on revert → loaded;<br>3. unknown ID → not found for both | 1. DisbursementServiceTest.disburseMarksApprovedReimbursement;<br>2. DisbursementServiceTest.revertUndoesItsOwnDisbursementAndRetiresReference;<br>3. DisbursementServiceTest.disburseAndRevertRejectUnknownExpense |
| require (private) | 1. draft → conflict;<br>2. pending President → conflict;<br>3. rejected → conflict | 1. DisbursementServiceTest.disburseRequiresApproval#1;<br>2. DisbursementServiceTest.disburseRequiresApproval#2;<br>3. DisbursementServiceTest.disburseRequiresApproval#3 |

### ExpenseQueryService

| Method | Input/setup → expected result | Automated coverage |
|---|---|---|
| search | 1. associate → own requests, chosen status;<br>2. Finance → Finance queue;<br>3. President → President queue | 1. ExpenseQueryServiceTest.searchScopesByRole#1;<br>2. ExpenseQueryServiceTest.searchScopesByRole#2;<br>3. ExpenseQueryServiceTest.searchScopesByRole#4 |
| totals | 1. all sums 0;<br>2. all sums 10;<br>3. all sums 999.99 | 1. ExpenseQueryServiceTest.totalsMapsSums#1;<br>2. ExpenseQueryServiceTest.totalsMapsSums#2;<br>3. ExpenseQueryServiceTest.totalsMapsSums#3 |
| eventTotals | 1. event 1 → its totals;<br>2. event 2 → its totals;<br>3. event 3 → its totals | 1. ExpenseQueryServiceTest.eventReads#1;<br>2. ExpenseQueryServiceTest.eventReads#2;<br>3. ExpenseQueryServiceTest.eventReads#3 |
| reserved | 1. event 1 → 1;<br>2. event 2 → 2;<br>3. event 3 → 3 | 1. ExpenseQueryServiceTest.eventReads#1;<br>2. ExpenseQueryServiceTest.eventReads#2;<br>3. ExpenseQueryServiceTest.eventReads#3 |
| existsForEvent | 1. event 1 → false;<br>2. event 2 → true;<br>3. event 3 → true | 1. ExpenseQueryServiceTest.eventReads#1;<br>2. ExpenseQueryServiceTest.eventReads#2;<br>3. ExpenseQueryServiceTest.eventReads#3 |
| snapshot | 1. APPROVED expense → mapped;<br>2. DISBURSED expense → mapped;<br>3. REJECTED expense → mapped | 1. ExpenseQueryServiceTest.snapshots#1;<br>2. ExpenseQueryServiceTest.snapshots#2;<br>3. ExpenseQueryServiceTest.snapshots#3 |
| snapshotsByStatus | 1. APPROVED expense → mapped;<br>2. DISBURSED expense → mapped;<br>3. REJECTED expense → mapped | 1. ExpenseQueryServiceTest.snapshots#1;<br>2. ExpenseQueryServiceTest.snapshots#2;<br>3. ExpenseQueryServiceTest.snapshots#3 |

### Budget lock, officer check, classification and ownership

| Method | Input/setup → expected result | Automated coverage |
|---|---|---|
| EventBudgetGuard.lock | 1. no row → created then locked;<br>2. row exists → reused;<br>3. another request created it first → still locks | 1. EventBudgetGuardTest.lockCreatesMissingRowThenLocksIt;<br>2. EventBudgetGuardTest.lockReusesExistingRow;<br>3. EventBudgetGuardTest.lockToleratesAnotherRequestCreatingTheRowFirst |
| OfficerDirectory.requireActive | 1. identity returns a full name → that name;<br>2. identity down → username from token;<br>3. inactive officer → not found | 1. OfficerDirectoryTest.requireActiveReturnsDisplayName#1;<br>2. OfficerDirectoryTest.requireActiveFallsBackToJwtDuringOutage;<br>3. OfficerDirectoryTest.requireActiveRejectsInactiveOfficer |
| OfficerDirectory.require (private) | 1. role now FINANCE_HEAD → denied;<br>2. role now ADMIN → denied;<br>3. no role → denied | 1. OfficerDirectoryTest.requireActiveRejectsChangedRole#1;<br>2. OfficerDirectoryTest.requireActiveRejectsChangedRole#2;<br>3. OfficerDirectoryTest.requireActiveRejectsChangedRole#3 |
| ExpenseThreshold.classify | 1. 4999.99 → MINOR;<br>2. 5000 → MAJOR;<br>3. 90000 → MAJOR | 1. ExpenseThresholdTest.classify#2;<br>2. ExpenseThresholdTest.classify#3;<br>3. ExpenseThresholdTest.classify#5 |
| AccountSecurity.isOwnRequest | 1. owner → true;<br>2. stranger → false;<br>3. null ID or user → false | 1. AccountSecurityTest.isOwnRequestTrueForOwner;<br>2. AccountSecurityTest.isOwnRequestFalseForStranger;<br>3. AccountSecurityTest.isOwnRequestFalseForNulls |

### Repositories (H2)

| Method | Input/setup → expected result | Automated coverage |
|---|---|---|
| ExpenseRepository.findByIdAndRequesterUsername | 1. PHP 1.00 row → match and non-match behave correctly;<br>2. PHP 2.50 row → same;<br>3. PHP 9000.00 row → same | 1. ExpenseRepositoryTest.ownershipAndLock#1;<br>2. ExpenseRepositoryTest.ownershipAndLock#2;<br>3. ExpenseRepositoryTest.ownershipAndLock#3 |
| ExpenseRepository.existsByIdAndRequesterUsername | 1. PHP 1.00 row → match and non-match behave correctly;<br>2. PHP 2.50 row → same;<br>3. PHP 9000.00 row → same | 1. ExpenseRepositoryTest.ownershipAndLock#1;<br>2. ExpenseRepositoryTest.ownershipAndLock#2;<br>3. ExpenseRepositoryTest.ownershipAndLock#3 |
| ExpenseRepository.existsByEventId | 1. PHP 1.00 row → match and non-match behave correctly;<br>2. PHP 2.50 row → same;<br>3. PHP 9000.00 row → same | 1. ExpenseRepositoryTest.ownershipAndLock#1;<br>2. ExpenseRepositoryTest.ownershipAndLock#2;<br>3. ExpenseRepositoryTest.ownershipAndLock#3 |
| ExpenseRepository.lockById | 1. PHP 1.00 row → match and non-match behave correctly;<br>2. PHP 2.50 row → same;<br>3. PHP 9000.00 row → same | 1. ExpenseRepositoryTest.ownershipAndLock#1;<br>2. ExpenseRepositoryTest.ownershipAndLock#2;<br>3. ExpenseRepositoryTest.ownershipAndLock#3 |
| ExpenseRepository.findByStatusOrderByCreatedAtAsc | 1. two matches → oldest first;<br>2. other statuses → excluded;<br>3. no match → empty | 1. ExpenseRepositoryTest.findByStatusReturnsOldestFirst;<br>2. ExpenseRepositoryTest.findByStatusExcludesOtherStatuses;<br>3. ExpenseRepositoryTest.findByStatusReturnsEmptyListWhenNothingMatches |
| ExpenseRepository.search | 1. no owner or status → 2 rows;<br>2. owner and status → 1 row;<br>3. unknown owner → none | 1. ExpenseRepositoryTest.searchFilters#1;<br>2. ExpenseRepositoryTest.searchFilters#2;<br>3. ExpenseRepositoryTest.searchFilters#3 |
| ExpenseRepository.sumBudgetReservedByEvent | 1. DRAFT → counted;<br>2. APPROVED → counted;<br>3. REJECTED → not counted | 1. ExpenseRepositoryTest.reservationRule#1;<br>2. ExpenseRepositoryTest.reservationRule#5;<br>3. ExpenseRepositoryTest.reservationRule#6 |
| ExpenseRepository.sumRequestedByEvent | 1. amounts in units of 1 → expected total;<br>2. units of 10 → expected total;<br>3. units of 100 → expected total | 1. ExpenseRepositoryTest.sums#1;<br>2. ExpenseRepositoryTest.sums#2;<br>3. ExpenseRepositoryTest.sums#3 |
| ExpenseRepository.sumByEventAndStatuses | 1. amounts in units of 1 → expected total;<br>2. units of 10 → expected total;<br>3. units of 100 → expected total | 1. ExpenseRepositoryTest.sums#1;<br>2. ExpenseRepositoryTest.sums#2;<br>3. ExpenseRepositoryTest.sums#3 |
| ExpenseRepository.sumAllRequested | 1. amounts in units of 1 → expected total;<br>2. units of 10 → expected total;<br>3. units of 100 → expected total | 1. ExpenseRepositoryTest.sums#1;<br>2. ExpenseRepositoryTest.sums#2;<br>3. ExpenseRepositoryTest.sums#3 |
| ExpenseRepository.sumByStatuses | 1. amounts in units of 1 → expected total;<br>2. units of 10 → expected total;<br>3. units of 100 → expected total | 1. ExpenseRepositoryTest.sums#1;<br>2. ExpenseRepositoryTest.sums#2;<br>3. ExpenseRepositoryTest.sums#3 |
| ExpenseRepository.sumByType | 1. amounts in units of 1 → expected total;<br>2. units of 10 → expected total;<br>3. units of 100 → expected total | 1. ExpenseRepositoryTest.sums#1;<br>2. ExpenseRepositoryTest.sums#2;<br>3. ExpenseRepositoryTest.sums#3 |
| ExpenseRepository.sumByLevel | 1. amounts in units of 1 → expected total;<br>2. units of 10 → expected total;<br>3. units of 100 → expected total | 1. ExpenseRepositoryTest.sums#1;<br>2. ExpenseRepositoryTest.sums#2;<br>3. ExpenseRepositoryTest.sums#3 |
| EventBudgetLockRepository.lockByEventId | 1. event 1 → its row only;<br>2. event 2 → its row only;<br>3. event 3 → its row only | 1. EventBudgetLockRepositoryTest.lockByEventId#1;<br>2. EventBudgetLockRepositoryTest.lockByEventId#2;<br>3. EventBudgetLockRepositoryTest.lockByEventId#3 |

### Calls to other services

| Method | Input/setup → expected result | Automated coverage |
|---|---|---|
| EventClient.getEvent | 1. success → budget read, token forwarded;<br>2. 404 → not found;<br>3. 500 or timeout → unavailable | 1. EventClientWireMockTest.getEventReadsBodyIgnoresExtrasAndForwardsToken;<br>2. EventClientWireMockTest.getEventMaps404;<br>3. EventClientWireMockTest.getEventFailsClosedOnErrorAndTimeout |
| IdentityClient.getOfficer | 1. success → read; server error → null fallback;<br>2. username path called, token forwarded;<br>3. 404 → not found, no fallback | 1. EventClientWireMockTest.getOfficerReadsBodyAndFallsBackOnError;<br>2. EventClientWireMockTest.getOfficerCallsTheUsernamePathAndForwardsTheToken;<br>3. EventClientWireMockTest.getOfficerKeepsUnknownOfficerAsNotFound |
| EventClientFallbackFactory.create | 1. connection refused → unavailable;<br>2. timeout → unavailable;<br>3. HTTP 500 → unavailable | 1. EventClientFallbackFactoryTest.createFailsClosedOnOutage#1;<br>2. EventClientFallbackFactoryTest.createFailsClosedOnOutage#2;<br>3. EventClientFallbackFactoryTest.createFailsClosedOnOutage#3 |
| IdentityClientFallbackFactory.create | 1. connection refused → null;<br>2. timeout → null;<br>3. HTTP 503 → null | 1. IdentityClientFallbackFactoryTest.createReturnsNullOnOutage#1;<br>2. IdentityClientFallbackFactoryTest.createReturnsNullOnOutage#2;<br>3. IdentityClientFallbackFactoryTest.createReturnsNullOnOutage#3 |

### Security and errors

| Method | Input/setup → expected result | Automated coverage |
|---|---|---|
| SecurityConfig.securityFilterChain | 1. empty header → JSON 401;<br>2. Basic header → 401;<br>3. bad bearer token → 401 | 1. SecurityConfigTest.protectedPathsReturnJson401#1;<br>2. SecurityConfigTest.protectedPathsReturnJson401#2;<br>3. SecurityConfigTest.protectedPathsReturnJson401#3 |
| SecurityConfig.jwtFilterRegistration | 1. registration → disabled;<br>2. registration → wraps the given filter;<br>3. running app → disabled | 1. SecurityConfigTest.jwtFilterRegistrationDisablesTheServletCopy;<br>2. SecurityConfigTest.jwtFilterRegistrationWrapsTheGivenFilter;<br>3. SecurityConfigTest.jwtFilterRegistrationInTheRunningAppIsDisabled |
| SecurityConfig.noUsers | 1. `user` → not found;<br>2. `admin` → not found;<br>3. `root` → not found | 1. SecurityConfigTest.noUsersExist#1;<br>2. SecurityConfigTest.noUsersExist#2;<br>3. SecurityConfigTest.noUsersExist#3 |
| GlobalExceptionHandler.handleConcurrency | 1. optimistic lock → 409;<br>2. pessimistic lock → 409;<br>3. general concurrency failure → 409 | 1. GlobalExceptionHandlerTest.handleConcurrency#1;<br>2. GlobalExceptionHandlerTest.handleConcurrency#2;<br>3. GlobalExceptionHandlerTest.handleConcurrency#3 |
| GlobalExceptionHandler.handleUnexpected | 1. PATCH not supported → 405;<br>2. PUT not supported → 405;<br>3. TRACE not supported → 405 | 1. GlobalExceptionHandlerTest.handleUnexpectedKeepsFrameworkStatus#1;<br>2. GlobalExceptionHandlerTest.handleUnexpectedKeepsFrameworkStatus#2;<br>3. GlobalExceptionHandlerTest.handleUnexpectedKeepsFrameworkStatus#3 |

### Entities and DTOs

| Method | Input/setup → expected result | Automated coverage |
|---|---|---|
| ExpenseRequest.onCreate | 1. new entity → DRAFT, equal timestamps;<br>2. preset times → replaced;<br>3. approved major request → status and stages unchanged | 1. ExpenseRequestTest.lifecycle#1;<br>2. ExpenseRequestTest.onCreateReplacesAnyPresetTimestamps;<br>3. ExpenseRequestTest.onCreateLeavesStatusAndStagesAlone |
| ExpenseRequest.onUpdate | 1. after create → update time advances;<br>2. creation time kept;<br>3. old update time → replaced | 1. ExpenseRequestTest.lifecycle#2;<br>2. ExpenseRequestTest.onUpdateKeepsCreationTime;<br>3. ExpenseRequestTest.onUpdateReplacesAnOlderUpdateTime |
| EventBudgetLock constructor | 1. key 1 → stored;<br>2. key 2 → stored;<br>3. key 3 → stored | 1. ExpenseRequestTest.keyConstructors#1;<br>2. ExpenseRequestTest.keyConstructors#2;<br>3. ExpenseRequestTest.keyConstructors#3 |
| RetiredTransfer constructor | 1. key 1 → stored;<br>2. key 2 → stored;<br>3. key 3 → stored | 1. ExpenseRequestTest.keyConstructors#1;<br>2. ExpenseRequestTest.keyConstructors#2;<br>3. ExpenseRequestTest.keyConstructors#3 |
| ExpenseResponseDTO.from | 1. DRAFT → mapped;<br>2. APPROVED → mapped;<br>3. REJECTED → mapped | 1. ExpenseRequestTest.dtoFactories#1;<br>2. ExpenseRequestTest.dtoFactories#2;<br>3. ExpenseRequestTest.dtoFactories#3 |
| ExpenseSnapshotDTO.from | 1. DRAFT → mapped;<br>2. APPROVED → mapped;<br>3. REJECTED → mapped | 1. ExpenseRequestTest.dtoFactories#1;<br>2. ExpenseRequestTest.dtoFactories#2;<br>3. ExpenseRequestTest.dtoFactories#3 |
| ExpenseSnapshotDTO.shorten (private) | 1. 200 characters → unchanged length;<br>2. 201 → cut to 200;<br>3. 500 → cut to 200 | 1. ExpenseRequestTest.snapshotFitsTreasuryColumns#2;<br>2. ExpenseRequestTest.snapshotFitsTreasuryColumns#3;<br>3. ExpenseRequestTest.snapshotFitsTreasuryColumns#4 |

### Frontend (Vitest)

| Method | Input/setup → expected result | Automated coverage |
|---|---|---|
| searchExpenses | 1. no filters → page 0, size 10;<br>2. blank filters → omitted;<br>3. page and level → sent | 1. expenseApi searchExpenses({}) sends only filled filters;<br>2. expenseApi searchExpenses({"status":"","requester":""}) sends only filled filters;<br>3. expenseApi searchExpenses({"page":2,"level":"MAJOR"}) sends only filled filters |
| createExpense | 1. expense 1 → correct path;<br>2. expense 2 → correct path;<br>3. expense 3 → correct path | 1. expenseApi draft calls use the right paths for expense 1;<br>2. expenseApi draft calls use the right paths for expense 2;<br>3. expenseApi draft calls use the right paths for expense 3 |
| updateExpense | 1. expense 1 → correct path;<br>2. expense 2 → correct path;<br>3. expense 3 → correct path | 1. expenseApi draft calls use the right paths for expense 1;<br>2. expenseApi draft calls use the right paths for expense 2;<br>3. expenseApi draft calls use the right paths for expense 3 |
| deleteExpense | 1. expense 1 → correct path;<br>2. expense 2 → correct path;<br>3. expense 3 → correct path | 1. expenseApi draft calls use the right paths for expense 1;<br>2. expenseApi draft calls use the right paths for expense 2;<br>3. expenseApi draft calls use the right paths for expense 3 |
| submitExpense | 1. expense 1 → correct path;<br>2. expense 2 → correct path;<br>3. expense 3 → correct path | 1. expenseApi draft calls use the right paths for expense 1;<br>2. expenseApi draft calls use the right paths for expense 2;<br>3. expenseApi draft calls use the right paths for expense 3 |
| decideExpense | 1. comment with spaces → trimmed;<br>2. rejection with comment → sent;<br>3. blank comment → null | 1. expenseApi decideExpense(true, " ok ") trims the comment;<br>2. expenseApi decideExpense(false, "no") trims the comment;<br>3. expenseApi decideExpense(true, "  ") trims the comment |
| describeExpenseError | 1. no response → cannot reach server;<br>2. 409 with message → that message;<br>3. validation details → field message | 1. expenseApi describeExpenseError gives a readable message 0;<br>2. expenseApi describeExpenseError gives a readable message 1;<br>3. expenseApi describeExpenseError gives a readable message 4 |
| formatPeso | 1. 0 → ₱0.00;<br>2. 1234.5 → ₱1,234.50;<br>3. 5000 → ₱5,000.00 | 1. expenseApi formatPeso(0);<br>2. expenseApi formatPeso(1234.5);<br>3. expenseApi formatPeso(5000) |
| label | 1. DRAFT → readable text;<br>2. EVENT_EXPENSE → readable text;<br>3. PENDING_FINANCE_APPROVAL → readable text | 1. expenseApi label(DRAFT);<br>2. expenseApi label(EVENT_EXPENSE);<br>3. expenseApi label(PENDING_FINANCE_APPROVAL) |
| validateDraft | 1. blank description → error;<br>2. amount 0 → error;<br>3. event expense without event → error | 1. validateDraft rejects REIMBURSEMENT " " 1 event "";<br>2. validateDraft rejects REIMBURSEMENT "x" 0 event "";<br>3. validateDraft rejects EVENT_EXPENSE "x" 1 event "" |
| ExpenseFormPage | 1. new event expense → trimmed values sent;<br>2. existing draft → updated;<br>3. invalid then over budget → local and server errors | 1. ExpenseFormPage creates an event expense draft;<br>2. ExpenseFormPage updates an existing draft;<br>3. ExpenseFormPage blocks invalid input and shows server errors |
| ExpenseFormPage.submit | 1. new event expense → trimmed values sent;<br>2. existing draft → updated;<br>3. invalid then over budget → local and server errors | 1. ExpenseFormPage creates an event expense draft;<br>2. ExpenseFormPage updates an existing draft;<br>3. ExpenseFormPage blocks invalid input and shows server errors |
| ExpenseDetailPage | 1. reimbursement → Finance only, no Close;<br>2. major rejected → all stages and comment;<br>3. Close → callback once | 1. ExpenseDetailPage shows only the Finance stage for a reimbursement;<br>2. ExpenseDetailPage shows all three stages, level and event for a major rejected expense;<br>3. ExpenseDetailPage calls onClose when Close is clicked |
| MyExpensesPage | 1. draft → edit, submit, delete shown;<br>2. approved → no draft actions;<br>3. delete → only after confirmation | 1. MyExpensesPage lists my expenses with draft actions;<br>2. MyExpensesPage hides draft actions on submitted requests;<br>3. MyExpensesPage deletes only after confirmation |
| ApprovalQueuePage | 1. queue → request with history;<br>2. filters → applied and cleared;<br>3. next page fails → error shown | 1. ApprovalQueuePage shows queued requests with their decision history;<br>2. ApprovalQueuePage applies and clears filters;<br>3. ApprovalQueuePage pages through the queue and reports load errors |
| ApprovalQueuePage.QueueItem | 1. Approve → decision and comment sent;<br>2. Reject → decision and comment sent;<br>3. refused → server message shown | 1. ApprovalQueuePage Approve sends the decision and comment;<br>2. ApprovalQueuePage Reject sends the decision and comment;<br>3. ApprovalQueuePage shows why a decision failed |
| ApprovalQueuePage.change | 1. Event ID filter → searched from page 1;<br>2. From filter → searched from page 1;<br>3. To filter → searched from page 1 | 1. ApprovalQueuePage changing the Event ID filter searches with it;<br>2. ApprovalQueuePage changing the From filter searches with it;<br>3. ApprovalQueuePage changing the To filter searches with it |

## Full test run inventory

| Test run | Result |
|---|---|
| AccountSecurityTest.isOwnRequestTrueForOwner | Pass |
| AccountSecurityTest.isOwnRequestFalseForNulls | Pass |
| AccountSecurityTest.isOwnRequestFalseForStranger | Pass |
| ConfigurationTest.openApiDescribesAJwtAndReturnsIndependentCopies | Pass |
| ConfigurationTest.openApiRequiresBearerOnEveryOperation | Pass |
| ConfigurationTest.openApiDeclaresBearerSecurity | Pass |
| ConfigurationTest.mainStartsTheApplication#1 | Pass |
| ConfigurationTest.mainStartsTheApplication#2 | Pass |
| ConfigurationTest.mainStartsTheApplication#3 | Pass |
| DisbursementServiceTest.disburseAndRevertRejectUnknownExpense | Pass |
| DisbursementServiceTest.disburseRequiresApproval#1 | Pass |
| DisbursementServiceTest.disburseRequiresApproval#2 | Pass |
| DisbursementServiceTest.disburseRequiresApproval#3 | Pass |
| DisbursementServiceTest.disburseIsIdempotentForSameReference | Pass |
| DisbursementServiceTest.revertIgnoresAnotherReferenceButStillRetiresIt | Pass |
| DisbursementServiceTest.disburseKeepsTheFinalBudgetCheck#1 | Pass |
| DisbursementServiceTest.disburseKeepsTheFinalBudgetCheck#2 | Pass |
| DisbursementServiceTest.disburseKeepsTheFinalBudgetCheck#3 | Pass |
| DisbursementServiceTest.disburseRejectsSecondReference | Pass |
| DisbursementServiceTest.disburseRejectsRetiredReference | Pass |
| DisbursementServiceTest.revertUndoesItsOwnDisbursementAndRetiresReference | Pass |
| DisbursementServiceTest.disburseRejectsDifferentAmount | Pass |
| DisbursementServiceTest.disburseMarksApprovedReimbursement | Pass |
| DisbursementServiceTest.disburseChangesNothingWhenEventServiceIsDown | Pass |
| DisbursementServiceTest.revertIsANoOpWhenRepeated | Pass |
| EventBudgetGuardTest.lockCreatesMissingRowThenLocksIt | Pass |
| EventBudgetGuardTest.lockReusesExistingRow | Pass |
| EventBudgetGuardTest.lockToleratesAnotherRequestCreatingTheRowFirst | Pass |
| EventBudgetGuardTest.lockFailsIfRowCannotBeLocked | Pass |
| EventBudgetLockRepositoryTest.lockByEventId#1 | Pass |
| EventBudgetLockRepositoryTest.lockByEventId#2 | Pass |
| EventBudgetLockRepositoryTest.lockByEventId#3 | Pass |
| EventClientFallbackFactoryTest.createFailsClosedOnOutage#1 | Pass |
| EventClientFallbackFactoryTest.createFailsClosedOnOutage#2 | Pass |
| EventClientFallbackFactoryTest.createFailsClosedOnOutage#3 | Pass |
| EventClientFallbackFactoryTest.createKeepsNotFound | Pass |
| EventClientWireMockTest.getOfficerKeepsUnknownOfficerAsNotFound | Pass |
| EventClientWireMockTest.getOfficerReadsBodyAndFallsBackOnError | Pass |
| EventClientWireMockTest.getEventFailsClosedOnErrorAndTimeout | Pass |
| EventClientWireMockTest.getEventMaps404 | Pass |
| EventClientWireMockTest.getOfficerCallsTheUsernamePathAndForwardsTheToken | Pass |
| EventClientWireMockTest.getEventReadsBodyIgnoresExtrasAndForwardsToken | Pass |
| ExpenseControllerTest.endpointsEnforceRoles#1 | Pass |
| ExpenseControllerTest.endpointsEnforceRoles#2 | Pass |
| ExpenseControllerTest.endpointsEnforceRoles#3 | Pass |
| ExpenseControllerTest.endpointsEnforceRoles#4 | Pass |
| ExpenseControllerTest.endpointsEnforceRoles#5 | Pass |
| ExpenseControllerTest.endpointsEnforceRoles#6 | Pass |
| ExpenseControllerTest.endpointsEnforceRoles#7 | Pass |
| ExpenseControllerTest.endpointsEnforceRoles#8 | Pass |
| ExpenseControllerTest.endpointsEnforceRoles#9 | Pass |
| ExpenseControllerTest.endpointsEnforceRoles#10 | Pass |
| ExpenseControllerTest.endpointsEnforceRoles#11 | Pass |
| ExpenseControllerTest.endpointsEnforceRoles#12 | Pass |
| ExpenseControllerTest.endpointsEnforceRoles#13 | Pass |
| ExpenseControllerTest.endpointsEnforceRoles#14 | Pass |
| ExpenseControllerTest.endpointsEnforceRoles#15 | Pass |
| ExpenseControllerTest.endpointsEnforceRoles#16 | Pass |
| ExpenseControllerTest.endpointsEnforceRoles#17 | Pass |
| ExpenseControllerTest.endpointsEnforceRoles#18 | Pass |
| ExpenseControllerTest.endpointsEnforceRoles#19 | Pass |
| ExpenseControllerTest.endpointsEnforceRoles#20 | Pass |
| ExpenseControllerTest.endpointsEnforceRoles#21 | Pass |
| ExpenseControllerTest.endpointsEnforceRoles#22 | Pass |
| ExpenseControllerTest.badParametersAre400#1 | Pass |
| ExpenseControllerTest.badParametersAre400#2 | Pass |
| ExpenseControllerTest.badParametersAre400#3 | Pass |
| ExpenseControllerTest.createValidates#1 | Pass |
| ExpenseControllerTest.createValidates#2 | Pass |
| ExpenseControllerTest.createValidates#3 | Pass |
| ExpenseControllerTest.createValidates#4 | Pass |
| ExpenseControllerTest.createValidates#5 | Pass |
| ExpenseQueryServiceTest.searchRejectsBadPaging#1 | Pass |
| ExpenseQueryServiceTest.searchRejectsBadPaging#2 | Pass |
| ExpenseQueryServiceTest.searchRejectsBadPaging#3 | Pass |
| ExpenseQueryServiceTest.searchScopesByRole#1 | Pass |
| ExpenseQueryServiceTest.searchScopesByRole#2 | Pass |
| ExpenseQueryServiceTest.searchScopesByRole#3 | Pass |
| ExpenseQueryServiceTest.searchScopesByRole#4 | Pass |
| ExpenseQueryServiceTest.snapshots#1 | Pass |
| ExpenseQueryServiceTest.snapshots#2 | Pass |
| ExpenseQueryServiceTest.snapshots#3 | Pass |
| ExpenseQueryServiceTest.eventReads#1 | Pass |
| ExpenseQueryServiceTest.eventReads#2 | Pass |
| ExpenseQueryServiceTest.eventReads#3 | Pass |
| ExpenseQueryServiceTest.totalsMapsSums#1 | Pass |
| ExpenseQueryServiceTest.totalsMapsSums#2 | Pass |
| ExpenseQueryServiceTest.totalsMapsSums#3 | Pass |
| ExpenseQueryServiceTest.searchRejectsReversedDatesAndAdmin | Pass |
| ExpenseRepositoryTest.findByStatusReturnsEmptyListWhenNothingMatches | Pass |
| ExpenseRepositoryTest.ownershipAndLock#1 | Pass |
| ExpenseRepositoryTest.ownershipAndLock#2 | Pass |
| ExpenseRepositoryTest.ownershipAndLock#3 | Pass |
| ExpenseRepositoryTest.reservationRule#1 | Pass |
| ExpenseRepositoryTest.reservationRule#2 | Pass |
| ExpenseRepositoryTest.reservationRule#3 | Pass |
| ExpenseRepositoryTest.reservationRule#4 | Pass |
| ExpenseRepositoryTest.reservationRule#5 | Pass |
| ExpenseRepositoryTest.reservationRule#6 | Pass |
| ExpenseRepositoryTest.reservationRule#7 | Pass |
| ExpenseRepositoryTest.sums#1 | Pass |
| ExpenseRepositoryTest.sums#2 | Pass |
| ExpenseRepositoryTest.sums#3 | Pass |
| ExpenseRepositoryTest.searchFilters#1 | Pass |
| ExpenseRepositoryTest.searchFilters#2 | Pass |
| ExpenseRepositoryTest.searchFilters#3 | Pass |
| ExpenseRepositoryTest.findByStatusReturnsOldestFirst | Pass |
| ExpenseRepositoryTest.findByStatusExcludesOtherStatuses | Pass |
| ExpenseRequestTest.onUpdateReplacesAnOlderUpdateTime | Pass |
| ExpenseRequestTest.onCreateLeavesStatusAndStagesAlone | Pass |
| ExpenseRequestTest.dtoFactories#1 | Pass |
| ExpenseRequestTest.dtoFactories#2 | Pass |
| ExpenseRequestTest.dtoFactories#3 | Pass |
| ExpenseRequestTest.lifecycle#1 | Pass |
| ExpenseRequestTest.lifecycle#2 | Pass |
| ExpenseRequestTest.lifecycle#3 | Pass |
| ExpenseRequestTest.onUpdateKeepsCreationTime | Pass |
| ExpenseRequestTest.keyConstructors#1 | Pass |
| ExpenseRequestTest.keyConstructors#2 | Pass |
| ExpenseRequestTest.keyConstructors#3 | Pass |
| ExpenseRequestTest.onCreateReplacesAnyPresetTimestamps | Pass |
| ExpenseRequestTest.snapshotFitsTreasuryColumns#1 | Pass |
| ExpenseRequestTest.snapshotFitsTreasuryColumns#2 | Pass |
| ExpenseRequestTest.snapshotFitsTreasuryColumns#3 | Pass |
| ExpenseRequestTest.snapshotFitsTreasuryColumns#4 | Pass |
| ExpenseRequestTest.snapshotDoesNotSplitAnEmoji | Pass |
| ExpenseServiceTest.createDraftRejectsEventExpenseWithoutEventAndTokenWithoutOfficerId | Pass |
| ExpenseServiceTest.createDraftReimbursementNeedsOnlyFinanceAndNoEventCall | Pass |
| ExpenseServiceTest.deleteDraftRemovesOwnedDraft | Pass |
| ExpenseServiceTest.deleteDraftHidesOtherPeoplesRequests | Pass |
| ExpenseServiceTest.decideRejectsFutureStageUnknownIdAndNonReviewerRole | Pass |
| ExpenseServiceTest.createDraftClassifiesEventExpense#1 | Pass |
| ExpenseServiceTest.createDraftClassifiesEventExpense#2 | Pass |
| ExpenseServiceTest.createDraftClassifiesEventExpense#3 | Pass |
| ExpenseServiceTest.submitRejectsRepeatAndMissingEvent | Pass |
| ExpenseServiceTest.submitReimbursementRequiresOnlyFinance | Pass |
| ExpenseServiceTest.decideMovesThroughStages#1 | Pass |
| ExpenseServiceTest.decideMovesThroughStages#2 | Pass |
| ExpenseServiceTest.decideMovesThroughStages#3 | Pass |
| ExpenseServiceTest.decideMovesThroughStages#4 | Pass |
| ExpenseServiceTest.decideMovesThroughStages#5 | Pass |
| ExpenseServiceTest.decideMovesThroughStages#6 | Pass |
| ExpenseServiceTest.decideMovesThroughStages#7 | Pass |
| ExpenseServiceTest.decideMovesThroughStages#8 | Pass |
| ExpenseServiceTest.updateDraftToReimbursementClearsLevel | Pass |
| ExpenseServiceTest.getOwnedReturnsOwnRequest#1 | Pass |
| ExpenseServiceTest.getOwnedReturnsOwnRequest#2 | Pass |
| ExpenseServiceTest.getOwnedReturnsOwnRequest#3 | Pass |
| ExpenseServiceTest.decideForbidsSelfApproval | Pass |
| ExpenseServiceTest.updateDraftRejectsNonDraft#1 | Pass |
| ExpenseServiceTest.updateDraftRejectsNonDraft#2 | Pass |
| ExpenseServiceTest.updateDraftRejectsNonDraft#3 | Pass |
| ExpenseServiceTest.decideRejectsRepeatDecision#1 | Pass |
| ExpenseServiceTest.decideRejectsRepeatDecision#2 | Pass |
| ExpenseServiceTest.getOwnedHidesForeignRequest | Pass |
| ExpenseServiceTest.updateDraftLeavesEntityUnchangedWhenOverBudget | Pass |
| ExpenseServiceTest.decideRejectsWrongState#1 | Pass |
| ExpenseServiceTest.decideRejectsWrongState#2 | Pass |
| ExpenseServiceTest.decideRejectsWrongState#3 | Pass |
| ExpenseServiceTest.updateDraftEditsAndExcludesItselfFromReservation | Pass |
| ExpenseServiceTest.submitEventExpenseRechecksTheBudget | Pass |
| ExpenseServiceTest.createDraftChecksThatAnOptionalLinkedEventExists | Pass |
| ExpenseServiceTest.createDraftSavesNothingWhenEventServiceIsDown | Pass |
| ExpenseServiceTest.deleteDraftRejectsSubmitted | Pass |
| ExpenseServiceTest.createDraftAllowsExactlyTheRemainingBudgetAndRejectsOneCentMore | Pass |
| ExpenseThresholdTest.classify#1 | Pass |
| ExpenseThresholdTest.classify#2 | Pass |
| ExpenseThresholdTest.classify#3 | Pass |
| ExpenseThresholdTest.classify#4 | Pass |
| ExpenseThresholdTest.classify#5 | Pass |
| ExpenseWorkflowIntegrationTest.majorExpenseGoesFromDraftToDisbursedAndBack | Pass |
| ExpenseWorkflowIntegrationTest.rejectionReleasesTheReservation | Pass |
| ExpenseWorkflowIntegrationTest.simultaneousDraftsCannotOverspendAnEvent#1 | Pass |
| ExpenseWorkflowIntegrationTest.simultaneousDraftsCannotOverspendAnEvent#2 | Pass |
| ExpenseWorkflowIntegrationTest.simultaneousDraftsCannotOverspendAnEvent#3 | Pass |
| GlobalExceptionHandlerTest.handleUnexpectedKeepsFrameworkStatus#1 | Pass |
| GlobalExceptionHandlerTest.handleUnexpectedKeepsFrameworkStatus#2 | Pass |
| GlobalExceptionHandlerTest.handleUnexpectedKeepsFrameworkStatus#3 | Pass |
| GlobalExceptionHandlerTest.sharedMappingsAreInherited | Pass |
| GlobalExceptionHandlerTest.handleUnexpectedHidesDetails | Pass |
| GlobalExceptionHandlerTest.handleConcurrency#1 | Pass |
| GlobalExceptionHandlerTest.handleConcurrency#2 | Pass |
| GlobalExceptionHandlerTest.handleConcurrency#3 | Pass |
| IdentityClientFallbackFactoryTest.createReturnsNullOnOutage#1 | Pass |
| IdentityClientFallbackFactoryTest.createReturnsNullOnOutage#2 | Pass |
| IdentityClientFallbackFactoryTest.createReturnsNullOnOutage#3 | Pass |
| IdentityClientFallbackFactoryTest.createDoesNotHideRealAnswers | Pass |
| InternalExpenseControllerTest.endpointsEnforceRoles#1 | Pass |
| InternalExpenseControllerTest.endpointsEnforceRoles#2 | Pass |
| InternalExpenseControllerTest.endpointsEnforceRoles#3 | Pass |
| InternalExpenseControllerTest.endpointsEnforceRoles#4 | Pass |
| InternalExpenseControllerTest.endpointsEnforceRoles#5 | Pass |
| InternalExpenseControllerTest.endpointsEnforceRoles#6 | Pass |
| InternalExpenseControllerTest.endpointsEnforceRoles#7 | Pass |
| InternalExpenseControllerTest.endpointsEnforceRoles#8 | Pass |
| InternalExpenseControllerTest.endpointsEnforceRoles#9 | Pass |
| InternalExpenseControllerTest.endpointsEnforceRoles#10 | Pass |
| InternalExpenseControllerTest.endpointsEnforceRoles#11 | Pass |
| InternalExpenseControllerTest.endpointsEnforceRoles#12 | Pass |
| InternalExpenseControllerTest.endpointsEnforceRoles#13 | Pass |
| InternalExpenseControllerTest.endpointsEnforceRoles#14 | Pass |
| InternalExpenseControllerTest.endpointsEnforceRoles#15 | Pass |
| InternalExpenseControllerTest.endpointsEnforceRoles#16 | Pass |
| InternalExpenseControllerTest.endpointsEnforceRoles#17 | Pass |
| InternalExpenseControllerTest.endpointsEnforceRoles#18 | Pass |
| InternalExpenseControllerTest.endpointsEnforceRoles#19 | Pass |
| InternalExpenseControllerTest.endpointsEnforceRoles#20 | Pass |
| InternalExpenseControllerTest.endpointsEnforceRoles#21 | Pass |
| InternalExpenseControllerTest.endpointsEnforceRoles#22 | Pass |
| InternalExpenseControllerTest.endpointsEnforceRoles#23 | Pass |
| InternalExpenseControllerTest.endpointsEnforceRoles#24 | Pass |
| InternalExpenseControllerTest.answersEventServiceWithBareValues#1 | Pass |
| InternalExpenseControllerTest.answersEventServiceWithBareValues#2 | Pass |
| InternalExpenseControllerTest.answersEventServiceWithBareValues#3 | Pass |
| InternalExpenseControllerTest.commandsAreValidated#1 | Pass |
| InternalExpenseControllerTest.commandsAreValidated#2 | Pass |
| InternalExpenseControllerTest.commandsAreValidated#3 | Pass |
| OfficerDirectoryTest.requireActiveRejectsChangedRole#1 | Pass |
| OfficerDirectoryTest.requireActiveRejectsChangedRole#2 | Pass |
| OfficerDirectoryTest.requireActiveRejectsChangedRole#3 | Pass |
| OfficerDirectoryTest.requireActiveRejectsInactiveOfficer | Pass |
| OfficerDirectoryTest.requireActiveRejectsWrongTokenRoleWithoutCallingIdentity | Pass |
| OfficerDirectoryTest.requireActiveFallsBackToJwtDuringOutage | Pass |
| OfficerDirectoryTest.requireActiveReturnsDisplayName#1 | Pass |
| OfficerDirectoryTest.requireActiveReturnsDisplayName#2 | Pass |
| OfficerDirectoryTest.requireActiveReturnsDisplayName#3 | Pass |
| SecurityConfigTest.protectedPathsReturnJson401#1 | Pass |
| SecurityConfigTest.protectedPathsReturnJson401#2 | Pass |
| SecurityConfigTest.protectedPathsReturnJson401#3 | Pass |
| SecurityConfigTest.publicPathsNeedNoToken#1 | Pass |
| SecurityConfigTest.publicPathsNeedNoToken#2 | Pass |
| SecurityConfigTest.publicPathsNeedNoToken#3 | Pass |
| SecurityConfigTest.jwtFilterRegistrationDisablesTheServletCopy | Pass |
| SecurityConfigTest.noUsersExist#1 | Pass |
| SecurityConfigTest.noUsersExist#2 | Pass |
| SecurityConfigTest.noUsersExist#3 | Pass |
| SecurityConfigTest.wrongRoleReturnsJson403#1 | Pass |
| SecurityConfigTest.wrongRoleReturnsJson403#2 | Pass |
| SecurityConfigTest.wrongRoleReturnsJson403#3 | Pass |
| SecurityConfigTest.jwtFilterRegistrationWrapsTheGivenFilter | Pass |
| SecurityConfigTest.jwtFilterRegistrationInTheRunningAppIsDisabled | Pass |
| expenseApi searchExpenses({}) sends only filled filters | Pass |
| expenseApi searchExpenses({"status":"","requester":""}) sends only filled filters | Pass |
| expenseApi searchExpenses({"page":2,"level":"MAJOR"}) sends only filled filters | Pass |
| expenseApi draft calls use the right paths for expense 1 | Pass |
| expenseApi draft calls use the right paths for expense 2 | Pass |
| expenseApi draft calls use the right paths for expense 3 | Pass |
| expenseApi decideExpense(true, " ok ") trims the comment | Pass |
| expenseApi decideExpense(false, "no") trims the comment | Pass |
| expenseApi decideExpense(true, "  ") trims the comment | Pass |
| expenseApi describeExpenseError gives a readable message 0 | Pass |
| expenseApi describeExpenseError gives a readable message 1 | Pass |
| expenseApi describeExpenseError gives a readable message 2 | Pass |
| expenseApi describeExpenseError gives a readable message 3 | Pass |
| expenseApi describeExpenseError gives a readable message 4 | Pass |
| expenseApi formatPeso(0) | Pass |
| expenseApi formatPeso(1234.5) | Pass |
| expenseApi formatPeso(5000) | Pass |
| expenseApi label(DRAFT) | Pass |
| expenseApi label(EVENT_EXPENSE) | Pass |
| expenseApi label(PENDING_FINANCE_APPROVAL) | Pass |
| ApprovalQueuePage shows queued requests with their decision history | Pass |
| ApprovalQueuePage Approve sends the decision and comment | Pass |
| ApprovalQueuePage Reject sends the decision and comment | Pass |
| ApprovalQueuePage shows why a decision failed | Pass |
| ApprovalQueuePage changing the Event ID filter searches with it | Pass |
| ApprovalQueuePage changing the From filter searches with it | Pass |
| ApprovalQueuePage changing the To filter searches with it | Pass |
| ApprovalQueuePage applies and clears filters | Pass |
| ApprovalQueuePage pages through the queue and reports load errors | Pass |
| ExpenseDetailPage shows only the Finance stage for a reimbursement | Pass |
| ExpenseDetailPage shows all three stages, level and event for a major rejected expense | Pass |
| ExpenseDetailPage calls onClose when Close is clicked | Pass |
| validateDraft rejects REIMBURSEMENT " " 1 event "" | Pass |
| validateDraft rejects REIMBURSEMENT "x" 0 event "" | Pass |
| validateDraft rejects REIMBURSEMENT "x" 1.001 event "" | Pass |
| validateDraft rejects EVENT_EXPENSE "x" 1 event "" | Pass |
| validateDraft rejects REIMBURSEMENT "x" 1 event "-2" | Pass |
| validateDraft accepts REIMBURSEMENT with event "" | Pass |
| validateDraft accepts REIMBURSEMENT with event "3" | Pass |
| validateDraft accepts EVENT_EXPENSE with event "3" | Pass |
| ExpenseFormPage creates an event expense draft | Pass |
| ExpenseFormPage updates an existing draft | Pass |
| ExpenseFormPage blocks invalid input and shows server errors | Pass |
| MyExpensesPage lists my expenses with draft actions | Pass |
| MyExpensesPage hides draft actions on submitted requests | Pass |
| MyExpensesPage filters by status | Pass |
| MyExpensesPage submits a draft | Pass |
| MyExpensesPage deletes only after confirmation | Pass |
| MyExpensesPage shows the server message when an action fails | Pass |
| MyExpensesPage shows a load error | Pass |
| MyExpensesPage opens details, the new form and the edit form, and pages | Pass |
| expense routes lets an associate open My Expenses from the nav | Pass |
| expense routes lets FINANCE_HEAD open the approval queue | Pass |
| expense routes lets OPERATIONS_HEAD open the approval queue | Pass |
| expense routes lets PRESIDENT open the approval queue | Pass |
| expense routes blocks /expenses for FINANCE_HEAD | Pass |
| expense routes blocks /approvals for ASSOCIATE | Pass |
| expense routes blocks /approvals for ADMIN | Pass |
