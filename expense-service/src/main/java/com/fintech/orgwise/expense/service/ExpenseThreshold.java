package com.fintech.orgwise.expense.service;

import com.fintech.orgwise.expense.entity.ExpenseLevel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/** Classifies event expenses: below the threshold is MINOR, equal or above is MAJOR. */
@Component
public class ExpenseThreshold {

    private final BigDecimal majorThreshold;

    /**
     * <p><b>Precondition:</b> majorThreshold is positive; it comes from
     * orgwise.expenses.major-threshold in the Config Server.</p>
     * <p><b>Postcondition:</b> The classifier uses this threshold.</p>
     *
     * @param majorThreshold smallest MAJOR amount
     */
    public ExpenseThreshold(@Value("${orgwise.expenses.major-threshold:5000.00}") BigDecimal majorThreshold) {
        this.majorThreshold = majorThreshold;
    }

    /**
     * Classifies an event expense as MINOR or MAJOR.
     *
     * <p><b>Precondition:</b> amount is non-null.</p>
     * <p><b>Postcondition:</b> No state changes; amounts at or above the threshold are MAJOR.</p>
     *
     * @param amount expense amount
     * @return its level
     */
    public ExpenseLevel classify(BigDecimal amount) {
        return amount.compareTo(majorThreshold) < 0 ? ExpenseLevel.MINOR : ExpenseLevel.MAJOR;
    }
}
