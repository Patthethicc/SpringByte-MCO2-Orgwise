package com.fintech.orgwise.reporting.client;

import com.fintech.orgwise.reporting.client.dto.ExpenseAggregateDTO;
import com.fintech.orgwise.reporting.client.dto.ExpenseAggregateDTO.EventExpenseAggregate;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/** Source of approved and disbursed expense commitments. */
@FeignClient(name = "expense-service", url = "${orgwise.clients.expense-service.url:}",
        path = "/api/v1/internal/expenses/aggregates", fallbackFactory = ExpenseClientFallbackFactory.class)
public interface ExpenseClient {

    /** @return the organization's approved and disbursed expense totals */
    @GetMapping
    ExpenseAggregateDTO getAggregate();

    /**
     * @param eventId positive event ID
     * @return totals for that event, including zero amounts when it has no expenses
     */
    @GetMapping("/events/{eventId}")
    EventExpenseAggregate getEventAggregate(@PathVariable("eventId") long eventId);
}
