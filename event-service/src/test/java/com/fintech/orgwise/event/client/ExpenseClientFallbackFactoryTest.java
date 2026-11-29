package com.fintech.orgwise.event.client;

import com.fintech.orgwise.event.exception.ServiceUnavailableException;
import feign.FeignException;
import feign.Request;
import feign.Request.HttpMethod;
import feign.Response;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Confirms downstream failures never fabricate a reserved amount or a false existence result.
 */
class ExpenseClientFallbackFactoryTest {

    private final ExpenseClientFallbackFactory factory = new ExpenseClientFallbackFactory();

    @Test
    void reservedAmountFallbackFailsClosed() {
        ExpenseClient fallback = factory.create(new RuntimeException("timeout"));
        assertThrows(ServiceUnavailableException.class, () -> fallback.getReservedAmount(3L));
    }

    @Test
    void existsFallbackFailsClosed() {
        ExpenseClient fallback = factory.create(new RuntimeException("connection reset"));
        assertThrows(ServiceUnavailableException.class, () -> fallback.hasExpenses(3L));
    }

    @Test
    void downstreamClientErrorsRemainBusinessErrors() {
        Request request = Request.create(
            HttpMethod.GET,
            "/",
            Map.of(),
            null,
            StandardCharsets.UTF_8,
            null
        );
        FeignException error = FeignException.errorStatus(
            "request",
            Response.builder()
                .status(404)
                .reason("Not Found")
                .request(request)
                .build()
        );

        assertSame(error, assertThrows(FeignException.class, () -> factory.create(error)));
    }
}