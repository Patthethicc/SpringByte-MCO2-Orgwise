package com.fintech.orgwise.event.client;

import com.fintech.orgwise.event.exception.ServiceUnavailableException;
import feign.FeignException;
import java.math.BigDecimal;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

/** Converts downstream transport/circuit-breaker failures into fail-closed errors. */
@Component
public class ExpenseClientFallbackFactory implements FallbackFactory<ExpenseClient> {

    @Override
    public ExpenseClient create(Throwable cause) {
        if (cause instanceof FeignException f && f.status() >= 400 && f.status() < 500) {
            throw f;
        }
        return new ExpenseClient() {
            @Override
            public BigDecimal getReservedAmount(Long eventId) {
                throw new ServiceUnavailableException(
                    "Expense service is unavailable; event budget was not changed.", cause);
            }

            @Override
            public Boolean hasExpenses(Long eventId) {
                throw new ServiceUnavailableException(
                    "Expense service is unavailable; event was not deleted.", cause);
            }
        };
    }
}