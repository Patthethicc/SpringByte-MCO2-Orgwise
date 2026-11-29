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

@org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest(controllers = com.fintech.orgwise.expense.controller.ExpenseController.class)
@com.fintech.orgwise.expense.support.WebSliceTest
class ExpenseControllerTest {
    @org.springframework.beans.factory.annotation.Autowired org.springframework.test.web.servlet.MockMvc mvc;
    @org.springframework.test.context.bean.override.mockito.MockitoBean ExpenseService expenses;
    @org.springframework.test.context.bean.override.mockito.MockitoBean ExpenseQueryService queries;

    static final String BASE = "/api/v1/expenses";
    static final String DRAFT = "{\"type\":\"REIMBURSEMENT\",\"description\":\"Taxi\",\"amount\":10}";

    org.springframework.test.web.servlet.ResultActions send(String method, String path, String role, String body)
            throws Exception {
        var request = org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .request(org.springframework.http.HttpMethod.valueOf(method), BASE + path);
        if (role != null) {
            request.header("Authorization", bearer("ana", role, 7L));
        }
        if (body != null) {
            request.contentType("application/json").content(body);
        }
        return mvc.perform(request);
    }

    @ParameterizedTest(name = "{0} {1} as {2} -> {4}")
    @CsvSource(delimiter = '|', value = {
            "POST|''|ASSOCIATE|draft|201", "POST|''|FINANCE_HEAD|draft|403", "POST|''|NONE|draft|401",
            "PUT|/1|ASSOCIATE|draft|200", "PUT|/1|PRESIDENT|draft|403", "PUT|/1|NONE|draft|401",
            "DELETE|/1|ASSOCIATE|none|200", "DELETE|/1|ADMIN|none|403", "DELETE|/1|NONE|none|401",
            "POST|/1/submit|ASSOCIATE|none|200", "POST|/1/submit|FINANCE_HEAD|none|403", "POST|/1/submit|NONE|none|401",
            "GET|/1|ASSOCIATE|none|200", "GET|/1|FINANCE_HEAD|none|403", "GET|/1|NONE|none|401",
            "GET|''|ASSOCIATE|none|200", "GET|''|PRESIDENT|none|200", "GET|''|ADMIN|none|403", "GET|''|NONE|none|401",
            "POST|/1/decision|FINANCE_HEAD|decision|200", "POST|/1/decision|ASSOCIATE|decision|403",
            "POST|/1/decision|NONE|decision|401"})
    void endpointsEnforceRoles(String method, String path, String role, String body, int expected) throws Exception {
        String json = body.equals("draft") ? DRAFT : body.equals("decision") ? "{\"approve\":true}" : null;
        send(method, path, role.equals("NONE") ? null : role, json)
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().is(expected));
    }

    @ParameterizedTest(name = "invalid draft {0}")
    @ValueSource(strings = {"{\"description\":\"x\",\"amount\":1}",
            "{\"type\":\"REIMBURSEMENT\",\"description\":\" \",\"amount\":1}",
            "{\"type\":\"REIMBURSEMENT\",\"description\":\"x\",\"amount\":0}",
            "{\"type\":\"REIMBURSEMENT\",\"description\":\"x\",\"amount\":1.001}",
            "{\"type\":\"BOGUS\"}"})
    void createValidates(String body) throws Exception {
        send("POST", "", "ASSOCIATE", body)
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isBadRequest());
        verifyNoInteractions(expenses);
    }

    @ParameterizedTest(name = "bad request {0}")
    @ValueSource(strings = {"/abc", "?status=NOPE", "?fromDate=yesterday"})
    void badParametersAre400(String path) throws Exception {
        send("GET", path, "ASSOCIATE", null)
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isBadRequest());
    }
}
