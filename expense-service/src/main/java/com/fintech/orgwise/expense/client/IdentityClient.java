package com.fintech.orgwise.expense.client;

import com.fintech.orgwise.expense.client.dto.OfficerSummaryDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

/** Calls identity-service. An outage falls back to the verified JWT. */
@FeignClient(name = "identity-service", url = "${orgwise.clients.identity-service.url:}",
        path = "/api/v1/internal/officers", fallbackFactory = IdentityClientFallbackFactory.class)
public interface IdentityClient {

    /**
     * Reads an officer's current role and status from identity-service.
     *
     * <p><b>Precondition:</b> username is non-null; the caller's bearer token is forwarded.</p>
     * <p><b>Postcondition:</b> No state changes in either service; during an outage the fallback
     * returns null.</p>
     *
     * @param username officer username
     * @return the officer, or null when identity-service is unavailable
     */
    @GetMapping("/{username}")
    OfficerSummaryDTO getOfficer(@PathVariable("username") String username);
}
