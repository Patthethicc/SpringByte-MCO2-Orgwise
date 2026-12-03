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
     * <p><b>Precondition:</b> page is zero or more and size is positive; the caller's token is
     * forwarded.</p>
     * <p><b>Postcondition:</b> No state changes in either service; failures are translated by the
     * fallback.</p>
     *
     * @param page zero-based page number
     * @param size number of events to request, up to 100
     * @return one page of events readable by the caller
     */
    @GetMapping
    ApiResponseDTO<PageResponseDTO<EventBudgetDTO>> getEvents(@RequestParam("page") int page,
                                                              @RequestParam("size") int size);

    /**
     * <p><b>Precondition:</b> id is positive; the caller's token is forwarded.</p>
     * <p><b>Postcondition:</b> No state changes in either service; a 404 becomes
     * ResourceNotFoundException.</p>
     *
     * @param id positive event ID
     * @return the event name and budget, or a 404 from Event for an unknown ID
     */
    @GetMapping("/{id}")
    ApiResponseDTO<EventBudgetDTO> getEvent(@PathVariable("id") long id);
}
