# Frontend verification

Run `npm test` and `npm run build` from frontend. The dashboard suite controls API responses to exercise the visual states independently of network timing.

| Component or behavior | Cases and expected results | Test source |
| --- | --- | --- |
| DataTable | Table caption and headers are accessible. A row renders numeric zero. Empty data shows the supplied message. | DataTable.test.tsx, FE-TBL-01 through FE-TBL-03 |
| StaleBanner | Fresh data omits the banner. A saved report announces its original timestamp. A fresh response removes the banner. | StaleBanner.test.tsx, FE-STALE-01 through FE-STALE-03 |
| ReportsDashboardPage | Loading disables refresh. Fresh totals show spending and budget. Zero and exceeded budgets receive explicit labels. Empty results have an empty state. Stale results retain their time and can recover. A cold 503 offers a retry. Other failures show the server message. | ReportsDashboardPage.test.tsx, FE-REP-01 through FE-REP-08 |
| Route and session | A guest goes to login with their original destination. A restored session is checked before access. The wrong role is denied and an allowed role can enter. | ProtectedRoute.test.tsx, AuthContext.test.tsx, expenseRoutes.test.tsx |
| Treasury | The account and ledger load. Finance can disburse and refresh. Dependency failure shows feedback. Read-only roles retain account and ledger access. | TreasuryPage.test.tsx |
