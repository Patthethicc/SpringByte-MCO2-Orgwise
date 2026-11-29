package com.fintech.orgwise.reporting.client;

import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

/** Supplies errors when Treasury cannot return its report data. */
@Component
public class TreasuryClientFallbackFactory implements FallbackFactory<TreasuryClient> {

    /**
     * @param cause failed Treasury call
     * @return fallback client that reports the failure without fabricating totals
     */
    @Override
    public TreasuryClient create(Throwable cause) {
        return () -> {
            throw UpstreamFailure.translate("treasury-service", cause, null);
        };
    }
}
