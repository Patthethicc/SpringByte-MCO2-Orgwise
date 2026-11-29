package com.fintech.orgwise.expense.client;

import com.fintech.orgwise.expense.client.dto.EventBudgetDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

/** Calls event-service. Failures fail closed. */
@FeignClient(name = "event-service", url = "${orgwise.clients.event-service.url:}",
        path = "/api/v1/internal/events", fallbackFactory = EventClientFallbackFactory.class)
public interface EventClient {

    /**
     * @param id event ID
     * @return the event and its planned budget
     */
    @GetMapping("/{id}")
    EventBudgetDTO getEvent(@PathVariable("id") Long id);
}
