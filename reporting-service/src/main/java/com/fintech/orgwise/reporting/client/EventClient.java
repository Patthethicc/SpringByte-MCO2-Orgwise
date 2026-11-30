package com.fintech.orgwise.reporting.client;

import com.fintech.orgwise.common.dto.ApiResponseDTO;
import com.fintech.orgwise.common.dto.PageResponseDTO;
import com.fintech.orgwise.reporting.client.dto.EventBudgetDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

/** Source of event identities, names and official budget allocations. */
@FeignClient(name = "event-service", url = "${orgwise.clients.event-service.url:}",
        path = "/api/v1/events", fallbackFactory = EventClientFallbackFactory.class)
public interface EventClient {

    /**
     * @param page zero-based page number
     * @param size number of events to request, up to 100
     * @return one page of events readable by the caller
     */
    @GetMapping
    ApiResponseDTO<PageResponseDTO<EventBudgetDTO>> getEvents(@RequestParam("page") int page,
                                                              @RequestParam("size") int size);

    /**
     * @param id positive event ID
     * @return the event name and budget, or a 404 from Event for an unknown ID
     */
    @GetMapping("/{id}")
    ApiResponseDTO<EventBudgetDTO> getEvent(@PathVariable("id") long id);
}
