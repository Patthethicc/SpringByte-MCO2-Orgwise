package com.fintech.orgwise.reporting.client;

import com.fintech.orgwise.reporting.client.dto.TreasuryAggregateDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

/** Source of the account balance and completed payments. */
@FeignClient(name = "treasury-service", url = "${orgwise.clients.treasury-service.url:}",
        path = "/api/v1/internal/treasury", fallbackFactory = TreasuryClientFallbackFactory.class)
public interface TreasuryClient {

    /** @return balance and completed transfer amounts from Treasury */
    @GetMapping("/aggregate")
    TreasuryAggregateDTO getAggregate();
}
