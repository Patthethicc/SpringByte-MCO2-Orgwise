package com.fintech.orgwise.expense.entity;

import jakarta.persistence.*;

/** A transfer reference that was reverted and must never disburse an expense again. */
@Entity
@Table(name = "retired_transfers")
public class RetiredTransfer {
    @Id @Column(length = 100)
    public String reference;

    /** Required by JPA. */
    protected RetiredTransfer() {
    }

    /**
     * @param reference reverted transfer reference
     */
    public RetiredTransfer(String reference) {
        this.reference = reference;
    }
}
