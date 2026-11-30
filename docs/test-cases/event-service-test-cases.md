# Event Service test cases

**Execution status:** unit and integration cases listed below were added/planned; execution is blocked in this workspace because Maven cannot update the user-level dependency cache and required Eureka/Surefire artifacts are not cached from the active repository. Do not interpret “expected” as an executed result.

| ID | Purpose / preconditions | Input | Expected output | Actual result |
|---|---|---|---|---|
| EVT-01 | Create a valid event | Name, location, date, positive budget | 201 with event DTO | Service unit test passed; HTTP controller test not run |
| EVT-02 | List and pagination | Events exist; page=0,size=2 | Envelope contains at most 2 events and page metadata | Not run |
| EVT-03 | Retrieve event | Existing ID | 200 event DTO | Not run |
| EVT-04 | Unknown event | Missing ID | 404 error body | Service unit test passed; HTTP mapping not run |
| EVT-05 | Invalid planned budget | Budget is 0, negative, missing or has >2 decimals | 400 validation error | Entity validation tests for zero budget and missing name passed; negative/scale/controller cases not run |
| EVT-06 | Budget decrease below reservations | Existing budget 20,000; reserved 15,000; proposed 10,000 | 409; no write | Service unit test passed |
| EVT-07 | Budget decrease above reservations | Existing 20,000; reserved 15,000; proposed 16,000 | Updated event | Service unit test passed |
| EVT-08 | Reservation dependency failure | Expense Service timeout/5xx during decrease | 503; no write | Fallback unit assertions passed; service-level HTTP mapping not run |
| EVT-09 | Delete with requests | `exists(eventId)` true | 409; event retained | Service unit test passed |
| EVT-10 | Delete without requests | `exists(eventId)` false | 204; event deleted | Service unit test passed |
| EVT-11 | Delete dependency failure | Expense Service unavailable | 503; event retained | Fallback implementation added; not run |
| EVT-12 | Write authorization | Non-President JWT POST/PUT/DELETE | 403 | Not run |
| EVT-13 | Internal event snapshot | Existing event ID | Raw `{id, plannedBudget}` | Not run |
| EVT-14 | Internal unknown event | Missing ID | 404 | Not run |
| EVT-15 | Circuit breaker fallback | Feign transport error | Explicit unavailable exception; no zero/false default | Fallback tests for both operations and downstream 404 passed |
