package com.fintech.orgwise.event.client;

import java.math.BigDecimal;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Feign boundary to the proposed internal expense reservation contract (see RFC-002).
 */
@FeignClient(
        name = "expense-service",
        url = "${orgwise.clients.expense-service.url:}",
        path = "/api/v1/internal/expenses",
        fallbackFactory = ExpenseClientFallbackFactory.class)
public interface ExpenseClient {

    /**
     * Returns active reserved amount for an event; the agreed status set is to be confirmed by Meg.
     */
    @GetMapping("/reserved-amount")
    BigDecimal getReservedAmount(@RequestParam("eventId") Long eventId);

    /**
     * Returns true when any expense request, including historical requests, exists for the event.
     */
    @GetMapping("/exists")
    Boolean hasExpenses(@RequestParam("eventId") Long eventId);
}