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
     * @param cause failed Event call
     * @return fallback client that preserves the meaning of the lookup failure
     */
    @Override
    public EventClient create(Throwable cause) {
        return new EventClient() {
            @Override
            public ApiResponseDTO<PageResponseDTO<EventBudgetDTO>> getEvents(int page, int size) {
                throw UpstreamFailure.translate("event-service", cause, null);
            }

            @Override
            public ApiResponseDTO<EventBudgetDTO> getEvent(long id) {
                throw UpstreamFailure.translate("event-service", cause, id);
            }
        };
    }
}
