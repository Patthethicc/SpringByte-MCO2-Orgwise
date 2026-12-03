package com.fintech.orgwise.reporting.client;

import com.fintech.orgwise.reporting.client.dto.ExpenseAggregateDTO;
import com.fintech.orgwise.reporting.client.dto.ExpenseAggregateDTO.EventExpenseAggregate;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

/** Supplies errors when Expense cannot return its report data. */
@Component
public class ExpenseClientFallbackFactory implements FallbackFactory<ExpenseClient> {

    /**
     * <p><b>Precondition:</b> None; cause may be null.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @param cause failed Expense call
     * @return fallback client that reports the failure without fabricating totals
     */
    @Override
    public ExpenseClient create(Throwable cause) {
        return new ExpenseClient() {
            /**
             * Fails the organization expense totals lookup with the translated exception.
             *
             * <p><b>Precondition:</b> The call to expense-service failed or the circuit is
             * open.</p>
             * <p><b>Postcondition:</b> No state changes; an outage lets the report fall back to a
             * snapshot.</p>
             *
             * @return never returns normally
             */
            @Override
            public ExpenseAggregateDTO getAggregate() {
                throw UpstreamFailure.translate("expense-service", cause, null);
            }

            /**
             * Fails the per-event expense totals lookup with the translated exception.
             *
             * <p><b>Precondition:</b> The call to expense-service failed or the circuit is
             * open.</p>
             * <p><b>Postcondition:</b> No state changes; an outage lets the report fall back to a
             * snapshot.</p>
             *
             * @param eventId requested event ID
             * @return never returns normally
             */
            @Override
            public EventExpenseAggregate getEventAggregate(long eventId) {
                throw UpstreamFailure.translate("expense-service", cause, null);
            }
        };
    }
}
