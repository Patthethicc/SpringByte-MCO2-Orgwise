package com.fintech.orgwise.reporting.client;

import com.fintech.orgwise.common.dto.ApiResponseDTO;
import com.fintech.orgwise.common.dto.PageResponseDTO;
import com.fintech.orgwise.reporting.client.dto.EventBudgetDTO;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

/** Supplies errors when Event cannot return its report data. */
@Component
public class EventClientFallbackFactory implements FallbackFactory<EventClient> {

    /**
     * <p><b>Precondition:</b> None; cause may be null.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @param cause failed Event call
     * @return fallback client that preserves the meaning of the lookup failure
     */
    @Override
    public EventClient create(Throwable cause) {
        return new EventClient() {
            /**
             * Fails the event list lookup with the translated exception.
             *
             * <p><b>Precondition:</b> The call to event-service failed or the circuit is open.</p>
             * <p><b>Postcondition:</b> No state changes; an outage lets the report fall back to a
             * snapshot.</p>
             *
             * @param page requested page
             * @param size requested page size
             * @return never returns normally
             */
            @Override
            public ApiResponseDTO<PageResponseDTO<EventBudgetDTO>> getEvents(int page, int size) {
                throw UpstreamFailure.translate("event-service", cause, null);
            }

            /**
             * Fails a single event lookup with the translated exception.
             *
             * <p><b>Precondition:</b> The call to event-service failed or the circuit is open.</p>
             * <p><b>Postcondition:</b> No state changes; a 404 is reported as not found rather than
             * as an outage.</p>
             *
             * @param id requested event ID
             * @return never returns normally
             */
            @Override
            public ApiResponseDTO<EventBudgetDTO> getEvent(long id) {
                throw UpstreamFailure.translate("event-service", cause, id);
            }
        };
    }
}
