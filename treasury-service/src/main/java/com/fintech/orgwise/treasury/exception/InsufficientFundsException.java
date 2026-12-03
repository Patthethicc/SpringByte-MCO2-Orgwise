package com.fintech.orgwise.treasury.exception;

import java.math.BigDecimal;

/** Thrown when the treasury balance cannot cover a disbursement (HTTP 422). */
public class InsufficientFundsException extends RuntimeException {

    private final BigDecimal available;
    private final BigDecimal requested;

    /**
     * <p><b>Precondition:</b> Both amounts are non-null.</p>
     * <p><b>Postcondition:</b> The exception carries both amounts and maps to HTTP 422.</p>
     *
     * @param available current balance
     * @param requested amount that was asked for
     */
    public InsufficientFundsException(BigDecimal available, BigDecimal requested) {
        super("Insufficient treasury funds: available " + available.toPlainString()
                + ", requested " + requested.toPlainString());
        this.available = available;
        this.requested = requested;
    }

    /**
     * Returns the balance when the debit was refused.
     *
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @return the balance when the debit was refused
     */
    public BigDecimal getAvailable() {
        return available;
    }

    /**
     * Returns the amount that was refused.
     *
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @return the amount that was refused
     */
    public BigDecimal getRequested() {
        return requested;
    }
}
