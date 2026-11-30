package com.fintech.orgwise.expense.entity;

/** Lifecycle state of an expense request. */
public enum ExpenseStatus {
    DRAFT, PENDING_FINANCE_APPROVAL, PENDING_OPERATIONS_APPROVAL,
    PENDING_PRESIDENT_APPROVAL, APPROVED, REJECTED, DISBURSED
}
