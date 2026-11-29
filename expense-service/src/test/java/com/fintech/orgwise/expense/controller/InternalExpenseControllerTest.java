package com.fintech.orgwise.expense.controller;

import com.fintech.orgwise.expense.client.*;
import com.fintech.orgwise.expense.client.dto.*;
import com.fintech.orgwise.expense.dto.*;
import com.fintech.orgwise.expense.entity.*;
import com.fintech.orgwise.expense.exception.*;
import com.fintech.orgwise.expense.repository.*;
import com.fintech.orgwise.expense.security.*;
import com.fintech.orgwise.expense.service.*;
import com.fintech.orgwise.expense.support.Fixtures;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import java.math.BigDecimal;
import java.util.*;
import static com.fintech.orgwise.expense.support.Fixtures.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest(controllers = com.fintech.orgwise.expense.controller.InternalExpenseController.class)
@com.fintech.orgwise.expense.support.WebSliceTest
class InternalExpenseControllerTest {
    @org.springframework.beans.factory.annotation.Autowired org.springframework.test.web.servlet.MockMvc mvc;
    @org.springframework.test.context.bean.override.mockito.MockitoBean ExpenseQueryService queries;
    @org.springframework.test.context.bean.override.mockito.MockitoBean DisbursementService disbursements;

    static final String COMMAND = "{\"transferReference\":\"r\",\"amount\":5}";

    @ParameterizedTest(name = "{0} {1} as {2} -> {3}")
    @CsvSource({
            "GET,/1,SERVICE,200", "GET,/1,FINANCE_HEAD,200", "GET,/1,ASSOCIATE,403",
            "GET,?status=APPROVED,SERVICE,200", "GET,?status=APPROVED,PRESIDENT,403", "GET,?status=APPROVED,NONE,401",
            "POST,/1/disburse,SERVICE,200", "POST,/1/disburse,ASSOCIATE,403", "POST,/1/disburse,NONE,401",
            "POST,/1/revert-disburse,FINANCE_HEAD,200", "POST,/1/revert-disburse,OPERATIONS_HEAD,403", "POST,/1/revert-disburse,NONE,401",
            "GET,/reserved-amount?eventId=3,PRESIDENT,200", "GET,/reserved-amount?eventId=3,SERVICE,200", "GET,/reserved-amount?eventId=3,ASSOCIATE,403",
            "GET,/exists?eventId=3,PRESIDENT,200", "GET,/exists?eventId=3,FINANCE_HEAD,200", "GET,/exists?eventId=3,ASSOCIATE,403",
            "GET,/aggregates,FINANCE_HEAD,200", "GET,/aggregates,SERVICE,200", "GET,/aggregates,PRESIDENT,200", "GET,/aggregates,ADMIN,200", "GET,/aggregates,ASSOCIATE,403",
            "GET,/aggregates/events/3,FINANCE_HEAD,200", "GET,/aggregates/events/3,SERVICE,200", "GET,/aggregates/events/3,PRESIDENT,200", "GET,/aggregates/events/3,ADMIN,200", "GET,/aggregates/events/3,ASSOCIATE,403"})
    void endpointsEnforceRoles(String method, String path, String role, int expected) throws Exception {
        var request = org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request(
                org.springframework.http.HttpMethod.valueOf(method), "/api/v1/internal/expenses" + path);
        if (!role.equals("NONE")) {
            request.header("Authorization", bearer("u", role, null));
        }
        if (method.equals("POST")) {
            request.contentType("application/json").content(COMMAND);
        }
        mvc.perform(request).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().is(expected));
    }

    @ParameterizedTest(name = "event-service contract: reserved {0}, exists {1}")
    @CsvSource({"0,false", "4000.00,true", "10000.50,true"})
    void answersEventServiceWithBareValues(String reserved, boolean exists) throws Exception {
        when(queries.reserved(3L)).thenReturn(money(reserved));
        when(queries.existsForEvent(3L)).thenReturn(exists);
        for (String[] call : new String[][]{{"reserved-amount", reserved}, {"exists", String.valueOf(exists)}}) {
            mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                    .get("/api/v1/internal/expenses/" + call[0]).param("eventId", "3")
                    .header("Authorization", bearer("prez", "PRESIDENT", 4L)))
                    .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content().string(call[1]));
        }
    }

    @ParameterizedTest(name = "invalid command {0}")
    @ValueSource(strings = {"{}", "{\"transferReference\":\"\",\"amount\":1}", "{\"transferReference\":\"r\"}"})
    void commandsAreValidated(String body) throws Exception {
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .post("/api/v1/internal/expenses/1/disburse").header("Authorization", bearer("u", "SERVICE", null))
                .contentType("application/json").content(body))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isBadRequest());
        verifyNoInteractions(disbursements);
    }
}
