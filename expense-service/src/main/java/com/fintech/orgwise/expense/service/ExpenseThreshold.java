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
     * @param majorThreshold smallest MAJOR amount
     */
    public ExpenseThreshold(@Value("${orgwise.expenses.major-threshold:5000.00}") BigDecimal majorThreshold) {
        this.majorThreshold = majorThreshold;
    }

    /**
     * @param amount expense amount
     * @return its level
     */
    public ExpenseLevel classify(BigDecimal amount) {
        return amount.compareTo(majorThreshold) < 0 ? ExpenseLevel.MINOR : ExpenseLevel.MAJOR;
    }
}
