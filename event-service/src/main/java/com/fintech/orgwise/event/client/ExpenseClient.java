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
     *
     * <p><b>Precondition:</b> eventId is non-null; the caller's bearer token is forwarded.</p>
     * <p><b>Postcondition:</b> No state changes in either service; an outage raises
     * ServiceUnavailableException through the fallback.</p>
     *
     * @param eventId event whose reservations are summed
     * @return the total amount reserved by the event's active expense requests
     */
    @GetMapping("/reserved-amount")
    BigDecimal getReservedAmount(@RequestParam("eventId") Long eventId);

    /**
     * Returns true when any expense request, including historical requests, exists for the event.
     *
     * <p><b>Precondition:</b> eventId is non-null; the caller's bearer token is forwarded.</p>
     * <p><b>Postcondition:</b> No state changes in either service; an outage raises
     * ServiceUnavailableException through the fallback.</p>
     *
     * @param eventId event to check
     * @return true if any expense request references the event
     */
    @GetMapping("/exists")
    Boolean hasExpenses(@RequestParam("eventId") Long eventId);
}