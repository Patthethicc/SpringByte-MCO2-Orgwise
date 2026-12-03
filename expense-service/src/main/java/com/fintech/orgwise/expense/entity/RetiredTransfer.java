package com.fintech.orgwise.expense.entity;

import jakarta.persistence.*;

/** A transfer reference that was reverted and must never disburse an expense again. */
@Entity
@Table(name = "retired_transfers")
public class RetiredTransfer {
    @Id @Column(length = 100)
    public String reference;

    /**
     * Required by JPA.
     *
     * <p><b>Precondition:</b> Called only by JPA when loading a row.</p>
     * <p><b>Postcondition:</b> An empty instance exists for JPA to populate.</p>
     */
    protected RetiredTransfer() {
    }

    /**
     * Records a reverted transfer reference.
     *
     * <p><b>Precondition:</b> reference is non-blank.</p>
     * <p><b>Postcondition:</b> An unsaved row for the reference exists.</p>
     *
     * @param reference reverted transfer reference
     */
    public RetiredTransfer(String reference) {
        this.reference = reference;
    }
}
