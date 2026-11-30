package com.fintech.orgwise.expense;

import com.fintech.orgwise.expense.client.*;
import com.fintech.orgwise.expense.client.dto.*;
import com.fintech.orgwise.expense.dto.ExpenseRequestDTO;
import com.fintech.orgwise.expense.entity.ExpenseType;
import com.fintech.orgwise.common.exception.BusinessRuleException;
import com.fintech.orgwise.expense.repository.*;
import com.fintech.orgwise.expense.service.ExpenseService;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.*;
import java.util.concurrent.*;

import static com.fintech.orgwise.expense.support.Fixtures.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

/** Whole service on H2; only the other services are mocked. */
@SpringBootTest
@AutoConfigureMockMvc
class ExpenseWorkflowIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired ExpenseRepository expenses;
    @Autowired EventBudgetLockRepository locks;
    @Autowired RetiredTransferRepository retired;
    @Autowired ExpenseService service;
    @MockitoBean EventClient events;
    @MockitoBean IdentityClient identity; // returns null: the JWT fallback

    @BeforeEach
    void clean() {
        expenses.deleteAll();
        locks.deleteAll();
        retired.deleteAll();
        when(events.getEvent(3L)).thenReturn(new EventBudgetDTO(3L, "Forum", money("10000.00")));
    }

    JsonNode call(String method, String path, String user, String role, String body, int expected) throws Exception {
        var builder = request(HttpMethod.valueOf(method), "/api/v1" + path).header("Authorization", bearer(user, role, 7L));
        if (body != null) {
            builder.contentType("application/json").content(body);
        }
        var response = mvc.perform(builder).andReturn().getResponse();
        assertEquals(expected, response.getStatus(), response.getContentAsString());
        return JsonMapper.builder().build().readTree(response.getContentAsString());
    }

    @Test
    void majorExpenseGoesFromDraftToDisbursedAndBack() throws Exception {
        long id = call("POST", "/expenses", "ana", "ASSOCIATE",
                "{\"type\":\"EVENT_EXPENSE\",\"description\":\"Venue\",\"amount\":6000,\"eventId\":3}", 201)
                .at("/data/id").asLong();
        call("POST", "/expenses/" + id + "/submit", "ana", "ASSOCIATE", null, 200);
        String yes = "{\"approve\":true,\"comment\":\"ok\"}";
        call("POST", "/expenses/" + id + "/decision", "pres", "PRESIDENT", yes, 409);
        call("POST", "/expenses/" + id + "/decision", "finance", "FINANCE_HEAD", yes, 200);
        call("POST", "/expenses/" + id + "/decision", "ops", "OPERATIONS_HEAD", yes, 200);
        assertEquals(1, call("GET", "/expenses", "pres", "PRESIDENT", null, 200).at("/data/totalElements").asInt());
        call("POST", "/expenses/" + id + "/decision", "pres", "PRESIDENT", yes, 200);

        String command = "{\"transferReference\":\"t-1\",\"amount\":6000.00}";
        String path = "/internal/expenses/" + id;
        call("POST", path + "/disburse", "finance", "FINANCE_HEAD", command, 200);
        call("POST", path + "/disburse", "finance", "FINANCE_HEAD", command, 200);
        assertEquals("t-1", call("GET", path, "treasury-service", "SERVICE", null, 200).at("/transferReference").asString());
        call("POST", path + "/revert-disburse", "treasury-service", "SERVICE", command, 200);
        call("POST", path + "/disburse", "finance", "FINANCE_HEAD", command, 409); // late retry of a reverted transfer
        call("POST", path + "/disburse", "finance", "FINANCE_HEAD", command.replace("t-1", "t-2"), 200);
        assertEquals(0, call("GET", "/internal/expenses/aggregates", "f", "FINANCE_HEAD", null, 200)
                .at("/disbursed").decimalValue().compareTo(money("6000")));
    }

    @Test
    void rejectionReleasesTheReservation() throws Exception {
        String body = "{\"type\":\"EVENT_EXPENSE\",\"description\":\"V\",\"amount\":10000,\"eventId\":3}";
        long id = call("POST", "/expenses", "ana", "ASSOCIATE", body, 201).at("/data/id").asLong();
        call("POST", "/expenses", "ana", "ASSOCIATE", body, 409);
        call("POST", "/expenses/" + id + "/submit", "ana", "ASSOCIATE", null, 200);
        call("POST", "/expenses/" + id + "/decision", "finance", "FINANCE_HEAD", "{\"approve\":false}", 200);
        call("POST", "/expenses", "ana", "ASSOCIATE", body, 201);
    }

    @RepeatedTest(3)
    void simultaneousDraftsCannotOverspendAnEvent() throws Exception {
        var dto = new ExpenseRequestDTO(ExpenseType.EVENT_EXPENSE, "V", money("3000.00"), 3L);
        var start = new CountDownLatch(1);
        var pool = Executors.newFixedThreadPool(8);
        try {
            List<Future<Boolean>> results = new ArrayList<>();
            for (int i = 0; i < 8; i++) {
                results.add(pool.submit(() -> {
                    start.await();
                    try {
                        service.createDraft(ANA, dto);
                        return true;
                    } catch (BusinessRuleException overBudget) {
                        return false;
                    }
                }));
            }
            start.countDown();
            int accepted = 0;
            for (var result : results) {
                accepted += result.get(30, TimeUnit.SECONDS) ? 1 : 0;
            }
            assertEquals(3, accepted);
        } finally {
            pool.shutdownNow();
        }
        assertEquals(0, expenses.sumBudgetReservedByEvent(3L, null).compareTo(money("9000")));
    }
}
