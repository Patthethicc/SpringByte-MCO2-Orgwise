package com.fintech.orgwise.expense.client;

import com.fintech.orgwise.expense.client.dto.EventBudgetDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

/** Calls event-service. Failures fail closed. */
@FeignClient(name = "event-service", url = "${orgwise.clients.event-service.url:}",
        path = "/api/v1/internal/events", fallbackFactory = EventClientFallbackFactory.class)
public interface EventClient {

    /**
     * Reads an event's planned budget from event-service.
     *
     * <p><b>Precondition:</b> id is non-null; the caller's bearer token is forwarded.</p>
     * <p><b>Postcondition:</b> No state changes in either service; an outage raises
     * ServiceUnavailableException through the fallback, so the write that needed the budget changes
     * nothing.</p>
     *
     * @param id event ID
     * @return the event and its planned budget
     */
    @GetMapping("/{id}")
    EventBudgetDTO getEvent(@PathVariable("id") Long id);
}
