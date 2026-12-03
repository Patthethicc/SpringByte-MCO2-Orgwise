package com.fintech.orgwise.treasury.entity;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Lifecycle of a {@link TransferRecord} inside the disbursement saga.
 *
 * <ul>
 *   <li>{@link #PENDING} - funds were debited locally, expense-service has not confirmed yet.</li>
 *   <li>{@link #COMPLETED} - expense-service marked the expense {@code DISBURSED}; final.</li>
 *   <li>{@link #FAILED} - the compensating transaction refunded the balance; final.</li>
 * </ul>
 */
@Schema(description = "Lifecycle of a transfer inside the disbursement saga")
public enum TransferStatus {
    /** Funds are held: the local debit committed but the remote step is still outstanding. */
    @Schema(description = "Funds are held; expense-service has not confirmed yet") PENDING,
    /** Both saga steps succeeded. */
    @Schema(description = "Both saga steps succeeded; final") COMPLETED,
    /** The saga was compensated and the funds were returned to the treasury. */
    @Schema(description = "The saga was compensated and the funds returned; final") FAILED;

    /**
     * Tells whether a transfer in this status blocks a new disbursement of the same expense.
     *
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @return {@code true} for {@link #PENDING} and {@link #COMPLETED}
     */
    public boolean isActive() {
        return this == PENDING || this == COMPLETED;
    }
}
