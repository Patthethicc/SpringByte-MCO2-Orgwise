package com.fintech.orgwise.event.client;

import com.fintech.orgwise.event.exception.ServiceUnavailableException;
import feign.FeignException;
import java.math.BigDecimal;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

/** Converts downstream transport/circuit-breaker failures into fail-closed errors. */
@Component
public class ExpenseClientFallbackFactory implements FallbackFactory<ExpenseClient> {

    /**
     * Builds the fallback used when a call to expense-service fails. A 4xx answer is passed through
     * unchanged; any other failure makes the operation fail closed.
     *
     * <p><b>Precondition:</b> cause is non-null.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @param cause the failure that triggered the fallback
     * @return a client whose methods all throw ServiceUnavailableException
     * @throws FeignException if the failure was a 4xx response from expense-service
     */
    @Override
    public ExpenseClient create(Throwable cause) {
        if (cause instanceof FeignException f && f.status() >= 400 && f.status() < 500) {
            throw f;
        }
        return new ExpenseClient() {
            /**
             * Fails a budget reduction closed while expense-service is unavailable.
             *
             * <p><b>Precondition:</b> The circuit is open or the call failed.</p>
             * <p><b>Postcondition:</b> The event's budget is unchanged.</p>
             *
             * @param eventId event whose budget was being lowered
             * @return never returns normally
             * @throws ServiceUnavailableException always, so the budget is not changed
             */
            @Override
            public BigDecimal getReservedAmount(Long eventId) {
                throw new ServiceUnavailableException(
                    "Expense service is unavailable; event budget was not changed.", cause);
            }

            /**
             * Fails an event deletion closed while expense-service is unavailable.
             *
             * <p><b>Precondition:</b> The circuit is open or the call failed.</p>
             * <p><b>Postcondition:</b> The event still exists.</p>
             *
             * @param eventId event that was being deleted
             * @return never returns normally
             * @throws ServiceUnavailableException always, so the event is not deleted
             */
            @Override
            public Boolean hasExpenses(Long eventId) {
                throw new ServiceUnavailableException(
                    "Expense service is unavailable; event was not deleted.", cause);
            }
        };
    }
}