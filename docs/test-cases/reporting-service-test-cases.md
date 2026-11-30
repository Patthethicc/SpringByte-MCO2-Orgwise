# Reporting service test cases

Run `./mvnw -pl reporting-service -am verify` with Java 17. The HTTP integration suite in
`ReportingIntegrationTest` loads the Reporting application, signs user JWTs and calls the
report endpoints through MockMvc. OpenFeign and Resilience4j call WireMock fixtures that follow
the Event, Expense and Treasury contracts. JPA writes snapshots into H2 with MySQL mode.

## Reports and source contracts

| ID | Setup and expected result | Executable test |
|---|---|---|
| RPT-01 | Three events include a zero budget. Organization money includes amounts outside those events. The summary joins the correct per-event amounts and forwards the same JWT to all three sources. | `joinsOrganizationTotalsByEventIdAndForwardsCallerToken` |
| RPT-02 | Events 7 and 8 have different allocations and payments. Request event 7 and receive only its budget, approved unpaid expenses and completed transfers. | `reportsOnlyTheRequestedEventAmounts` |
| RPT-03 | Event 9 has zero planned budget, no expenses and no transfers. The event exists and its monetary amounts are zero. | `returnsZeroAmountsForExistingEventWithoutExpensesOrTransfers` |
| RPT-04 | Event returns an empty list. Organization payments and commitments remain visible. The budget sums to zero. | `permitsAnEmptyOrganizationAndKeepsGeneralExpensesAndTransfers` |
| RPT-05 | Event 7 has a snapshot, then Event returns 404 while Expense is unavailable. The request returns 404. | `confirmedMissingEventWinsOverMonetaryOutageEvenWithHistory` |
| RPT-06 | Event IDs -1, 0 and text each return 400. Reporting makes zero upstream calls. | `rejectsInvalidEventIdsWithoutCallingSources` |
| RPT-07 | Event returns 101 events over two pages. The summary includes all budgets. During an outage, all 101 events come back from the saved snapshot. | `readsEveryEventPageAndRestoresTheLargeSnapshot` |
| RPT-08 | Event claims four records and returns three. The saved summary and its original time remain intact. | `rejectsTruncatedEventPage` |
| RPT-09 | Expense replies with a different event ID. Reporting serves the previously saved report for the requested event. | `rejectsAnExpenseAggregateForTheWrongEvent` |

## Snapshot recovery and authorization

| ID | Setup and expected result | Executable test |
|---|---|---|
| RPT-10 | A successful summary is saved. Expense then returns 503. Reporting returns the same figures and time with `stale: true`. Expense recovers with a different amount, and Reporting saves a fresh summary with a later time. | `servesOriginalSummaryAndRecoversWithoutSavingTheStaleResponse` |
| RPT-11 | Event list, organization Expense, event Expense and Treasury each fail in separate runs when no snapshot exists. Each request returns 503 and inserts zero snapshots. | `returns503WithoutMatchingHistory` |
| RPT-12 | An event-7 snapshot exists. With Treasury unavailable, event 7 gets its saved figures, while event 8 and the summary return 503. | `eventOutageUsesOnlyMatchingEventSnapshot` |
| RPT-13 | A summary snapshot exists and includes event 7. A later event-7 request during an Expense outage still returns 503 without an event-7 snapshot. | `summaryOutageCannotUseSummaryToAnswerAnEventReport` |
| RPT-14 | An older event snapshot inserts after a newer one. Recovery selects by generation time. | `snapshotOrderingUsesGenerationTimeBeforeInsertionOrder` |
| RPT-15 | Expense supplies malformed JSON, missing fields, negative money or a disbursed amount greater than approval. Each failure preserves the complete snapshot. | `incompleteRefreshKeepsTheLastCompleteSnapshot` |
| RPT-16 | Expense repeatedly fails and the circuit opens. With the circuit open, Reporting uses the saved summary without calling Expense. A half-open probe after recovery builds a fresh summary. | `openCircuitServesHistoryWithoutCallingDependencyAndRecovers` |
| RPT-17 | With a snapshot present, source 401 and 403 are preserved. Redirect, unexpected 400 and aggregate 404 return 502. | `sourceRejectionNeverFallsBackToAnExistingSummary` |
| RPT-18 | Operations Head, Associate and SERVICE tokens get 403 on both report routes, even with complete saved reports. | `forbiddenCallerCannotReadEvenWhenSnapshotIsAvailable` |
| RPT-19 | A missing JWT and a malformed JWT each return 401 before contacting any source. | `missingAndInvalidCredentialsAreRejectedBeforeReadingSources` |
| RPT-20 | Event repeatedly returns a redirect, 401, 403 or 404 for an event with history. Reporting preserves the error status on each request because those responses do not count toward opening the circuit. | `repeatedSourceRejectionsCannotOpenCircuitAndExposeEventSnapshot` |
| RPT-21 | Treasury returns 500, 401 and 403 in separate runs. With no event snapshot, Reporting returns 503, 401 and 403 respectively, without inserting a snapshot. | `treasuryFailureWithNoHistoryReturnsTheExpectedStatus` |
| RPT-22 | Hibernate's MySQL mapping resolves the snapshot payload column to `LONGTEXT`, which can hold multi-event reports. | `ReportSnapshotTest.mysqlSnapshotPayloadColumnHoldsLargeReports` |

## Method coverage

These entries map methods to observable test cases. Constructors, record accessors and bean
factory methods run through the HTTP tests that instantiate their types.

| Method | Cases |
|---|---|
| `ReportController.getSummary`, `ReportService.getSummary` | RPT-01, RPT-04, RPT-07, RPT-10, RPT-11, RPT-15 |
| `ReportController.getEventReport`, `ReportService.getEventReport` | RPT-02, RPT-03, RPT-05, RPT-06, RPT-09, RPT-12 |
| `EventClient.getEvents`, `ReportService.getEvents`, `ReportService.getEventPage` | RPT-01, RPT-04, RPT-07, RPT-08 |
| `EventClient.getEvent`, `ReportService.checkEvent`, `ReportService.eventBody` | RPT-01, RPT-02, RPT-03, RPT-05, RPT-07 |
| `ExpenseClient.getAggregate`, `ReportService.approvedUnpaid`, `ReportService.hasAmount` | RPT-01, RPT-04, RPT-10, RPT-11, RPT-15, RPT-17 |
| `ExpenseClient.getEventAggregate`, `ReportService.eventReservation` | RPT-01, RPT-02, RPT-03, RPT-09, RPT-11, RPT-13 |
| `TreasuryClient.getAggregate`, `ReportService.getTreasury`, `ReportService.disbursements` | RPT-01, RPT-02, RPT-03, RPT-04, RPT-11, RPT-12 |
| `ReportService.requireComplete` | RPT-08, RPT-09, RPT-15 |
| `EventClientFallbackFactory.create` | RPT-05, RPT-11, RPT-14, RPT-20 |
| `ExpenseClientFallbackFactory.create` | RPT-10, RPT-11, RPT-13, RPT-15, RPT-16, RPT-17 |
| `TreasuryClientFallbackFactory.create` | RPT-11, RPT-12, RPT-21 |
| `UpstreamFailure.test`, `UpstreamFailure.translate`, `UpstreamFailure.isRejectionStatus` | RPT-05, RPT-11, RPT-16, RPT-17, RPT-20, RPT-21 |
| `GlobalExceptionHandler.handleSourceRejection` | RPT-17 (redirect, 400, aggregate 404), RPT-20 (repeated redirects) |
| `ReportService.generatedAt`, `SnapshotService.save` | RPT-01, RPT-02, RPT-10, RPT-14 |
| `ReportSnapshot.getPayload`, `SnapshotService.latest`, `ReportSnapshotRepository.findFirstByReportTypeAndEventIdOrderByGeneratedAtDescIdDesc` | RPT-10, RPT-12, RPT-13, RPT-14 |
| `FinancialSummaryDTO.asStale` | RPT-08, RPT-10, RPT-15, RPT-16 |
| `EventFinancialSummaryDTO.asStale` | RPT-09, RPT-12, RPT-14 |
| `SecurityConfig.securityFilterChain`, `SecurityConfig.jwtFilterRegistration`, `SecurityConfig.noUsers` | RPT-01, RPT-02, RPT-03, RPT-18, RPT-19 |
