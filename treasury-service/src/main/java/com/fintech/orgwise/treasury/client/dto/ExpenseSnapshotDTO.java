package com.fintech.orgwise.treasury.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

/**
 * What treasury needs to know about an expense, as returned by expense-service's internal API
 * ({@code GET /api/v1/internal/expenses/{id}}). Unknown fields are ignored so expense-service
 * can add fields without breaking treasury.
 *
 * @param id                expense ID
 * @param title             expense title
 * @param amount            requested amount
 * @param status            expense status, e.g. {@code APPROVED} or {@code DISBURSED}
 * @param requesterId       officer ID of the requester
 * @param requesterName     requester's display name
 * @param eventId           event the expense is charged to, may be {@code null}
 * @param transferReference reference of the transfer that disbursed it, if {@code DISBURSED}
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@Schema(description = "Expense snapshot returned by expense-service's internal API")
public record ExpenseSnapshotDTO(
        @Schema(description = "Expense ID", example = "1001") Long id,
        @Schema(description = "Expense title", example = "Venue rental") String title,
        @Schema(description = "Requested amount in PHP", example = "1500.00") BigDecimal amount,
        @Schema(description = "Expense status, e.g. APPROVED or DISBURSED", example = "APPROVED") String status,
        @Schema(description = "Officer ID of the requester", example = "7") Long requesterId,
        @Schema(description = "Requester's display name", example = "Juan Dela Cruz") String requesterName,
        @Schema(description = "Event the expense is charged to", example = "42") Long eventId,
        @Schema(description = "Reference of the transfer that disbursed it, if DISBURSED", example = "TRF-2026-000123") String transferReference) {

    /** Expense status that may be disbursed. */
    public static final String STATUS_APPROVED = "APPROVED";
    /** Expense status after a successful disbursement. */
    public static final String STATUS_DISBURSED = "DISBURSED";

    /**
     * Tells whether the expense is ready to be paid.
     *
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @return {@code true} if the expense is ready to be paid
     */
    public boolean isApproved() {
        return STATUS_APPROVED.equalsIgnoreCase(status);
    }

    /**
     * Tells whether this exact transfer paid the expense; used by the reconciler.
     *
     * <p><b>Precondition:</b> None; a null reference returns false.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @param reference a transfer reference
     * @return {@code true} if the expense is {@code DISBURSED} by exactly that transfer
     */
    public boolean isDisbursedBy(String reference) {
        return STATUS_DISBURSED.equalsIgnoreCase(status) && reference != null && reference.equals(transferReference);
    }
}
