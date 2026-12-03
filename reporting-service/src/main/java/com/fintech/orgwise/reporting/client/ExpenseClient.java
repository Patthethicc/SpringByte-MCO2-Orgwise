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

    /**
     * <p><b>Precondition:</b> A token is attached.</p>
     * <p><b>Postcondition:</b> No state changes in either service; failures are translated by the
     * fallback.</p>
     *
     * @return the organization's approved and disbursed expense totals
     */
    @GetMapping
    ExpenseAggregateDTO getAggregate();

    /**
     * <p><b>Precondition:</b> eventId is positive and was confirmed by event-service; a token is
     * attached.</p>
     * <p><b>Postcondition:</b> No state changes in either service; failures are translated by the
     * fallback.</p>
     *
     * @param eventId positive event ID
     * @return totals for that event, including zero amounts when it has no expenses
     */
    @GetMapping("/events/{eventId}")
    EventExpenseAggregate getEventAggregate(@PathVariable("eventId") long eventId);
}
