package com.fintech.orgwise.expense.exception;

import com.fintech.orgwise.common.exception.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import org.springframework.dao.*;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.HttpRequestMethodNotSupportedException;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class GlobalExceptionHandlerTest {
    final GlobalExceptionHandler handler = new GlobalExceptionHandler();
    final MockHttpServletRequest request = new MockHttpServletRequest("GET", "/p");

    static Stream<ConcurrencyFailureException> conflicts() {
        return Stream.of(new OptimisticLockingFailureException("a"), new PessimisticLockingFailureException("b"),
                new ConcurrencyFailureException("c"));
    }

    @ParameterizedTest
    @MethodSource("conflicts")
    void handleConcurrency(ConcurrencyFailureException ex) {
        assertEquals(409, handler.handleConcurrency(ex, request).getStatusCode().value());
    }

    @ParameterizedTest(name = "handleUnexpected keeps framework status for {0}")
    @ValueSource(strings = {"PATCH", "PUT", "TRACE"})
    void handleUnexpectedKeepsFrameworkStatus(String method) {
        var response = handler.handleUnexpected(new HttpRequestMethodNotSupportedException(method), request);
        assertEquals(405, response.getStatusCode().value());
    }

    @Test
    void handleUnexpectedHidesDetails() {
        var body = handler.handleUnexpected(new RuntimeException("secret"), request).getBody();
        assertEquals(500, body.status());
        assertFalse(body.message().contains("secret"));
    }

    @Test
    void sharedMappingsAreInherited() {
        assertEquals(404, handler.handleNotFound(new ResourceNotFoundException("m"), request).getStatusCode().value());
        assertEquals(409, handler.handleBusinessRule(new BusinessRuleException("m"), request).getStatusCode().value());
        assertEquals(503, handler.handleUnavailable(new ServiceUnavailableException("m"), request).getStatusCode().value());
    }
}
