package com.fintech.orgwise.reporting.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

/**
 * Expense amounts used to compute approved unpaid commitments.
 *
 * @param approved approved amount, including disbursed expenses
 * @param disbursed sum of expenses marked disbursed
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@Schema(description = "Expense amounts read from expense-service")
public record ExpenseAggregateDTO(
        @Schema(description = "Approved amount, including disbursed expenses", example = "80000.00") BigDecimal approved,
        @Schema(description = "Sum of expenses marked disbursed", example = "60000.00") BigDecimal disbursed) {

    /**
     * @param eventId event linked to these expenses
     * @param approved approved amount, including disbursed expenses
     * @param disbursed sum of expenses marked disbursed
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    @Schema(description = "Expense amounts for one event")
    public record EventExpenseAggregate(
            @Schema(description = "Event linked to these expenses", example = "42") Long eventId,
            @Schema(description = "Approved amount, including disbursed expenses", example = "15000.00") BigDecimal approved,
            @Schema(description = "Sum of expenses marked disbursed", example = "9000.00") BigDecimal disbursed) {
    }
}
