package com.fintech.orgwise.reporting.client;

import com.fintech.orgwise.reporting.client.dto.ExpenseAggregateDTO;
import com.fintech.orgwise.reporting.client.dto.ExpenseAggregateDTO.EventExpenseAggregate;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

/** Supplies errors when Expense cannot return its report data. */
@Component
public class ExpenseClientFallbackFactory implements FallbackFactory<ExpenseClient> {

    /**
     * @param cause failed Expense call
     * @return fallback client that reports the failure without fabricating totals
     */
    @Override
    public ExpenseClient create(Throwable cause) {
        return new ExpenseClient() {
            @Override
            public ExpenseAggregateDTO getAggregate() {
                throw UpstreamFailure.translate("expense-service", cause, null);
            }

            @Override
            public EventExpenseAggregate getEventAggregate(long eventId) {
                throw UpstreamFailure.translate("expense-service", cause, null);
            }
        };
    }
}
