package com.fintech.orgwise.expense.security;

import com.fintech.orgwise.expense.repository.ExpenseRepository;
import org.springframework.stereotype.Component;

/** Ownership checks. */
@Component("accountSecurity")
public class AccountSecurity {

    private final ExpenseRepository expenses;

    /**
     * <p><b>Precondition:</b> expenses is non-null.</p>
     * <p><b>Postcondition:</b> The component is ready to check ownership.</p>
     *
     * @param expenses expense storage
     */
    public AccountSecurity(ExpenseRepository expenses) {
        this.expenses = expenses;
    }

    /**
     * Checks whether a user requested an expense; used to block self-approval.
     *
     * <p><b>Precondition:</b> None; null arguments return false.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @param id       expense ID
     * @param username user to check
     * @return whether the user requested this expense
     */
    public boolean isOwnRequest(Long id, String username) {
        return id != null && username != null && expenses.existsByIdAndRequesterUsername(id, username);
    }
}
