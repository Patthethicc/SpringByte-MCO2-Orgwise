package com.fintech.orgwise.reporting;

import com.fintech.orgwise.common.security.JwtUtil;
import com.fintech.orgwise.common.security.Roles;
import com.fintech.orgwise.reporting.dto.EventFinancialSummaryDTO;
import com.fintech.orgwise.reporting.dto.FinancialSummaryDTO;
import com.fintech.orgwise.reporting.entity.ReportType;
import com.fintech.orgwise.reporting.repository.ReportSnapshotRepository;
import com.fintech.orgwise.reporting.service.SnapshotService;
import com.github.tomakehurst.wiremock.WireMockServer;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Locale;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ReportingIntegrationTest {

    private static final String REPORTS = "/api/v1/reports";
    private static final String EVENTS = "/api/v1/events";
    private static final String EVENT_PAGE = EVENTS + "?page=0&size=100";
    private static final String EXPENSES = "/api/v1/internal/expenses/aggregates";
    private static final String EVENT_EXPENSES = EXPENSES + "/events/";
    private static final String TREASURY = "/api/v1/internal/treasury/aggregate";
    private static final String EVENT_SEVEN = """
            {"id": 7, "name": "Finance Workshop", "plannedBudget": 10000.00}
            """;
    private static final String EVENT_EIGHT = """
            {"id": 8, "name": "Orientation", "plannedBudget": 20000.00}
            """;
    private static final String EVENT_NINE = """
            {"id": 9, "name": "Meetup", "plannedBudget": 0.00}
            """;
    private static final String RESERVATIONS = """
            {"requested": 9500.00, "approved": 8000.25, "disbursed": 6299.50,
             "reimbursements": 500, "eventExpenses": 9000.00}
            """;
    private static final String TRANSFERS = """
            {"balance": 93750.50, "currency": "PHP", "totalDisbursed": 6249.50,
             "completedTransfers": 3, "pendingTransfers": 1, "failedTransfers": 2,
             "byEvent": [{"eventId": 8, "totalDisbursed": 3500.00, "transferCount": 1},
                         {"eventId": 7, "totalDisbursed": 2500.25, "transferCount": 1}],
             "generatedAt": "2026-11-29T00:00:00Z"}
            """;
    private static final WireMockServer upstream = new WireMockServer(options().dynamicPort());

    @Autowired
    private MockMvc mvc;
    @Autowired
    private JwtUtil jwt;
    @Autowired
    private ObjectMapper json;
    @Autowired
    private ReportSnapshotRepository repository;
    @Autowired
    private SnapshotService snapshots;
    @Autowired
    private CircuitBreakerRegistry circuits;

    @DynamicPropertySource
    static void configureSources(DynamicPropertyRegistry properties) {
        upstream.start();
        properties.add("orgwise.clients.event-service.url", upstream::baseUrl);
        properties.add("orgwise.clients.expense-service.url", upstream::baseUrl);
        properties.add("orgwise.clients.treasury-service.url", upstream::baseUrl);
    }

    @AfterAll
    static void stopSources() {
        upstream.stop();
    }

    @BeforeEach
    void setup() {
        repository.deleteAll();
        circuits.getAllCircuitBreakers().forEach(circuit -> circuit.reset());
        upstream.resetAll();
        stubJson(EVENT_PAGE, eventPage(0, 3, 1, EVENT_EIGHT + "," + EVENT_SEVEN + "," + EVENT_NINE));
        stubJson(EVENTS + "/7", eventResponse(EVENT_SEVEN));
        stubJson(EVENTS + "/8", eventResponse(EVENT_EIGHT));
        stubJson(EVENTS + "/9", eventResponse(EVENT_NINE));
        stubJson(EXPENSES, RESERVATIONS);
        stubExpenseAggregate(7, "3500.50", "2500.25");
        stubExpenseAggregate(8, "3900.50", "3500");
        stubExpenseAggregate(9, "0", "0");
        stubJson(TREASURY, TRANSFERS);
    }

    @Test
    void joinsOrganizationTotalsByEventIdAndForwardsCallerToken() throws Exception {
        String token = token(Roles.FINANCE_HEAD);
        request("/summary", token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.treasuryBalance").value(93750.50))
                .andExpect(jsonPath("$.data.currency").value("PHP"))
                .andExpect(jsonPath("$.data.totalPlannedBudget").value(30000))
                .andExpect(jsonPath("$.data.totalDisbursed").value(6249.50))
                .andExpect(jsonPath("$.data.totalReserved").value(1700.75))
                .andExpect(jsonPath("$.data.events.length()").value(3))
                .andExpect(jsonPath("$.data.events[0].eventId").value(7))
                .andExpect(jsonPath("$.data.events[0].disbursedAmount").value(2500.25))
                .andExpect(jsonPath("$.data.events[0].reservedAmount").value(1000.25))
                .andExpect(jsonPath("$.data.events[1].eventId").value(8))
                .andExpect(jsonPath("$.data.events[1].disbursedAmount").value(3500))
                .andExpect(jsonPath("$.data.events[2].eventId").value(9))
                .andExpect(jsonPath("$.data.events[2].plannedBudget").value(0))
                .andExpect(jsonPath("$.data.stale").value(false));
        for (String path : new String[]{EVENT_PAGE, EXPENSES, TREASURY, EVENT_EXPENSES + "7", EVENT_EXPENSES + "8", EVENT_EXPENSES + "9"}) {
            upstream.verify(getRequestedFor(urlEqualTo(path))
                    .withHeader(HttpHeaders.AUTHORIZATION, equalTo("Bearer " + token)));
        }
        assertThat(repository.count()).isEqualTo(1);
    }

    @Test
    void reportsOnlyTheRequestedEventAmounts() throws Exception {
        request("/events/7", token(Roles.PRESIDENT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.eventId").value(7))
                .andExpect(jsonPath("$.data.eventName").value("Finance Workshop"))
                .andExpect(jsonPath("$.data.plannedBudget").value(10000))
                .andExpect(jsonPath("$.data.disbursedAmount").value(2500.25))
                .andExpect(jsonPath("$.data.reservedAmount").value(1000.25))
                .andExpect(jsonPath("$.data.currency").value("PHP"))
                .andExpect(jsonPath("$.data.stale").value(false));
        assertThat(repository.count()).isEqualTo(1);
    }

    @Test
    void returnsZeroAmountsForExistingEventWithoutExpensesOrTransfers() throws Exception {
        request("/events/9", token(Roles.ADMIN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.eventId").value(9))
                .andExpect(jsonPath("$.data.plannedBudget").value(0))
                .andExpect(jsonPath("$.data.disbursedAmount").value(0))
                .andExpect(jsonPath("$.data.reservedAmount").value(0));
    }

    @Test
    void permitsAnEmptyOrganizationAndKeepsGeneralExpensesAndTransfers() throws Exception {
        stubJson(EVENT_PAGE, eventPage(0, 0, 0, ""));
        request("/summary", token(Roles.FINANCE_HEAD))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.events").isEmpty())
                .andExpect(jsonPath("$.data.totalPlannedBudget").value(0))
                .andExpect(jsonPath("$.data.totalDisbursed").value(6249.50))
                .andExpect(jsonPath("$.data.totalReserved").value(1700.75));
    }

    @Test
    void servesOriginalSummaryAndRecoversWithoutSavingTheStaleResponse() throws Exception {
        JsonNode before = reportData(request("/summary", token(Roles.FINANCE_HEAD)));
        stubStatus(EXPENSES, 503);

        JsonNode stale = reportData(request("/summary", token(Roles.PRESIDENT)));
        assertStaleCopy(before, stale);
        assertThat(repository.count()).isEqualTo(1);

        stubJson(EXPENSES, """
                {"approved": 7500.00, "disbursed": 6249.50}
                """);

        JsonNode recovered = reportData(request("/summary", token(Roles.ADMIN)));
        assertThat(recovered.get("stale").booleanValue()).isFalse();
        assertThat(recovered.get("totalReserved").decimalValue()).isEqualByComparingTo("1250.50");
        assertThat(Instant.parse(recovered.get("generatedAt").asString()))
                .isAfter(Instant.parse(before.get("generatedAt").asString()));
        assertThat(repository.count()).isEqualTo(2);
    }

    @ParameterizedTest
    @ValueSource(strings = {EVENT_PAGE, EXPENSES, TREASURY, EVENT_EXPENSES + "8"})
    void returns503WithoutMatchingHistory(String failedPath) throws Exception {
        stubStatus(failedPath, 503);
        request("/summary", token(Roles.FINANCE_HEAD))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503));
        assertThat(repository.count()).isZero();
    }

    @Test
    void eventOutageUsesOnlyMatchingEventSnapshot() throws Exception {
        String token = token(Roles.FINANCE_HEAD);
        JsonNode eventSeven = reportData(request("/events/7", token));
        stubStatus(TREASURY, 500);

        assertStaleCopy(eventSeven, reportData(request("/events/7", token)));
        request("/events/8", token).andExpect(status().isServiceUnavailable());
        request("/summary", token).andExpect(status().isServiceUnavailable());
        assertThat(repository.count()).isEqualTo(1);
    }

    @ParameterizedTest
    @CsvSource({"500,503", "401,401", "403,403"})
    void treasuryFailureWithNoHistoryReturnsTheExpectedStatus(int treasuryStatus, int expectedStatus)
            throws Exception {
        stubStatus(TREASURY, treasuryStatus);

        request("/events/7", token(Roles.FINANCE_HEAD))
                .andExpect(status().is(expectedStatus))
                .andExpect(jsonPath("$.status").value(expectedStatus));
        assertThat(repository.count()).isZero();
    }

    @Test
    void summaryOutageCannotUseSummaryToAnswerAnEventReport() throws Exception {
        String token = token(Roles.FINANCE_HEAD);
        reportData(request("/summary", token));
        stubStatus(EVENT_EXPENSES + "7", 503);

        request("/events/7", token).andExpect(status().isServiceUnavailable());
        assertThat(repository.count()).isEqualTo(1);
    }

    @Test
    void confirmedMissingEventWinsOverMonetaryOutageEvenWithHistory() throws Exception {
        String token = token(Roles.FINANCE_HEAD);
        reportData(request("/events/7", token));
        stubStatus(EVENTS + "/7", 404);
        stubStatus(EVENT_EXPENSES + "7", 503);

        request("/events/7", token)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
        assertThat(repository.count()).isEqualTo(1);
    }

    @ParameterizedTest
    @CsvSource({"302,502", "400,502", "401,401", "403,403", "404,502"})
    void sourceRejectionNeverFallsBackToAnExistingSummary(int downstreamStatus, int expectedStatus)
            throws Exception {
        String token = token(Roles.FINANCE_HEAD);
        reportData(request("/summary", token));
        upstream.stubFor(get(urlEqualTo(EXPENSES)).willReturn(aResponse().withStatus(downstreamStatus)
                .withHeader(HttpHeaders.LOCATION, upstream.baseUrl() + TREASURY)));
        upstream.resetRequests();

        request("/summary", token)
                .andExpect(status().is(expectedStatus))
                .andExpect(jsonPath("$.status").value(expectedStatus));
        upstream.verify(0, getRequestedFor(urlEqualTo(TREASURY)));
        assertThat(repository.count()).isEqualTo(1);
    }

    @ParameterizedTest
    @CsvSource({"302,502", "401,401", "403,403", "404,404"})
    void repeatedSourceRejectionsCannotOpenCircuitAndExposeEventSnapshot(int sourceStatus, int expectedStatus)
            throws Exception {
        String token = token(Roles.FINANCE_HEAD);
        reportData(request("/events/7", token));
        stubStatus(EVENTS + "/7", sourceStatus);

        for (int index = 0; index < 7; index++) {
            request("/events/7", token).andExpect(status().is(expectedStatus));
        }
        assertThat(repository.count()).isEqualTo(1);
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "{\"approved\": 100.50}", "not-json",
            "{\"approved\": -10, \"disbursed\": 0}", "{\"approved\": 20, \"disbursed\": 25}"})
    void incompleteRefreshKeepsTheLastCompleteSnapshot(String defectiveExpense) throws Exception {
        String token = token(Roles.FINANCE_HEAD);
        JsonNode before = reportData(request("/summary", token));
        stubJson(EXPENSES, defectiveExpense);
        stubJson(TREASURY, TRANSFERS.replace("93750.50", "500"));

        assertStaleCopy(before, reportData(request("/summary", token)));
        assertThat(repository.count()).isEqualTo(1);
    }

    @Test
    void rejectsAnExpenseAggregateForTheWrongEvent() throws Exception {
        String token = token(Roles.FINANCE_HEAD);
        JsonNode before = reportData(request("/events/7", token));
        stubJson(EVENT_EXPENSES + "7", "{\"eventId\":8,\"approved\":400,\"disbursed\":0}");

        assertStaleCopy(before, reportData(request("/events/7", token)));
        assertThat(repository.count()).isEqualTo(1);
    }

    @Test
    void readsEveryEventPageAndRestoresTheLargeSnapshot() throws Exception {
        String firstPage = IntStream.rangeClosed(1, 100).mapToObj(ReportingIntegrationTest::event)
                .collect(Collectors.joining(","));
        stubJson(EVENT_PAGE, eventPage(0, 101, 2, firstPage));
        stubJson(EVENTS + "?page=1&size=100", eventPage(1, 101, 2, event(101)));
        IntStream.rangeClosed(1, 101).forEach(id -> stubExpenseAggregate(id, "0", "0"));

        String token = token(Roles.ADMIN);
        JsonNode before = reportData(request("/summary", token)
                .andExpect(jsonPath("$.data.events.length()").value(101))
                .andExpect(jsonPath("$.data.totalPlannedBudget").value(101))
                .andExpect(jsonPath("$.data.events[100].eventId").value(101)));
        stubStatus(EVENT_PAGE, 503);

        assertStaleCopy(before, reportData(request("/summary", token)));
        assertThat(repository.count()).isEqualTo(1);
    }

    @Test
    void rejectsTruncatedEventPage() throws Exception {
        String token = token(Roles.ADMIN);
        JsonNode before = reportData(request("/summary", token));
        stubJson(EVENT_PAGE, eventPage(0, 4, 1, EVENT_EIGHT + "," + EVENT_SEVEN + "," + EVENT_NINE));

        assertStaleCopy(before, reportData(request("/summary", token)));
        assertThat(repository.count()).isEqualTo(1);
    }

    @Test
    void openCircuitServesHistoryWithoutCallingDependencyAndRecovers() throws Exception {
        String token = token(Roles.FINANCE_HEAD);
        JsonNode before = reportData(request("/summary", token));
        stubStatus(EXPENSES, 503);
        for (int index = 0; index < 5; index++) {
            request("/summary", token).andExpect(status().isOk());
        }

        upstream.resetRequests();
        assertStaleCopy(before, reportData(request("/summary", token)));
        upstream.verify(0, getRequestedFor(urlEqualTo(EXPENSES)));

        stubJson(EXPENSES, RESERVATIONS);
        circuits.getAllCircuitBreakers().stream()
                .filter(circuit -> circuit.getState() == CircuitBreaker.State.OPEN)
                .forEach(circuit -> circuit.transitionToHalfOpenState());
        request("/summary", token).andExpect(status().isOk()).andExpect(jsonPath("$.data.stale").value(false));
        upstream.verify(1, getRequestedFor(urlEqualTo(EXPENSES)));
    }

    @ParameterizedTest
    @ValueSource(strings = {Roles.OPERATIONS_HEAD, Roles.ASSOCIATE, Roles.SERVICE})
    void forbiddenCallerCannotReadEvenWhenSnapshotIsAvailable(String role) throws Exception {
        String authorized = token(Roles.FINANCE_HEAD);
        reportData(request("/summary", authorized));
        reportData(request("/events/7", authorized));
        upstream.resetRequests();
        stubStatus(EVENT_PAGE, 503);

        request("/summary", token(role)).andExpect(status().isForbidden());
        request("/events/7", token(role)).andExpect(status().isForbidden());
        assertThat(upstream.getAllServeEvents()).isEmpty();
    }

    @Test
    void missingAndInvalidCredentialsAreRejectedBeforeReadingSources() throws Exception {
        request("/summary", null).andExpect(status().isUnauthorized());
        request("/events/7", "invalid-token").andExpect(status().isUnauthorized());
        assertThat(upstream.getAllServeEvents()).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"-1", "0", "invalid"})
    void rejectsInvalidEventIdsWithoutCallingSources(String id) throws Exception {
        request("/events/" + id, token(Roles.FINANCE_HEAD))
                .andExpect(status().isBadRequest());
        assertThat(upstream.getAllServeEvents()).isEmpty();
    }

    @Test
    void snapshotOrderingUsesGenerationTimeBeforeInsertionOrder() throws Exception {
        String token = token(Roles.FINANCE_HEAD);
        JsonNode fresh = reportData(request("/events/7", token));
        Instant lastYear = Instant.parse("2025-11-29T00:00:00Z");
        EventFinancialSummaryDTO older = new EventFinancialSummaryDTO(7L, "Older name", BigDecimal.ONE,
                BigDecimal.ZERO, BigDecimal.ZERO, "PHP", lastYear, false);
        snapshots.save(ReportType.EVENT, 7L, lastYear, older);
        stubStatus(EVENTS + "/7", 503);

        assertStaleCopy(fresh, reportData(request("/events/7", token)));
        assertThat(snapshots.latest(ReportType.SUMMARY, null, FinancialSummaryDTO.class)).isEmpty();
    }

    private static String event(int id) {
        return "{\"id\":" + id + ",\"name\":\"Event " + id + "\",\"plannedBudget\":1}";
    }

    private static String eventResponse(String data) {
        return "{\"success\":true,\"message\":\"Events retrieved.\",\"data\":" + data
                + ",\"timestamp\":\"2026-11-29T00:00:00Z\"}";
    }

    private static String eventPage(int page, int totalElements, int totalPages, String events) {
        return eventResponse("""
                {"content":[%s],"page":%d,"size":100,"totalElements":%d,"totalPages":%d}
                """.formatted(events, page, totalElements, totalPages));
    }

    private static void stubExpenseAggregate(int id, String approved, String disbursed) {
        stubJson(EVENT_EXPENSES + id, """
                {"eventId":%d,"requested":9000,"reserved":8000,"approved":%s,"disbursed":%s}
                """.formatted(id, approved, disbursed));
    }

    private static void stubJson(String path, String payload) {
        upstream.stubFor(get(urlEqualTo(path)).willReturn(okJson(payload)));
    }

    private static void stubStatus(String path, int status) {
        upstream.stubFor(get(urlEqualTo(path)).willReturn(aResponse().withStatus(status)));
    }

    private ResultActions request(String path, String token) throws Exception {
        MockHttpServletRequestBuilder request = org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .get(REPORTS + path);
        if (token != null) {
            request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        }
        return mvc.perform(request);
    }

    private String token(String role) {
        return jwt.generateToken(role.toLowerCase(Locale.ROOT), role, 1L);
    }

    private JsonNode reportData(ResultActions request) throws Exception {
        return json.readTree(request.andExpect(status().isOk()).andReturn().getResponse().getContentAsString())
                .get("data");
    }

    private static void assertStaleCopy(JsonNode fresh, JsonNode stale) {
        assertThat(fresh.get("stale").booleanValue()).isFalse();
        assertThat(stale.get("stale").booleanValue()).isTrue();
        assertThat(stale.get("generatedAt").asString()).isEqualTo(fresh.get("generatedAt").asString());
        assertThat(((ObjectNode) stale.deepCopy()).put("stale", false)).isEqualTo(fresh);
    }
}
