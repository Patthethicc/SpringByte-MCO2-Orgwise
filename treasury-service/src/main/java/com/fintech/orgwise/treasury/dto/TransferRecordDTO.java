package com.fintech.orgwise.treasury.dto;

import com.fintech.orgwise.treasury.entity.TransferRecord;
import com.fintech.orgwise.treasury.entity.TransferStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Public view of one ledger row.
 *
 * @param id                  database ID
 * @param reference           saga / idempotency reference
 * @param expenseId           paid expense
 * @param eventId             event the expense belongs to
 * @param expenseTitle        snapshot of the expense title
 * @param amount              amount paid
 * @param recipientId         officer who was paid
 * @param recipientName       snapshot of the recipient's name
 * @param disbursedById       finance head who disbursed
 * @param disbursedByUsername finance head's username
 * @param status              saga status
 * @param failureReason       why it failed, if it did
 * @param revertPending       whether an expense-side revert is still unconfirmed
 * @param createdAt           creation time
 * @param completedAt         time the saga finished
 */
@Schema(description = "Public view of one transfer ledger row")
public record TransferRecordDTO(
        @Schema(description = "Database ID", example = "501") Long id,
        @Schema(description = "Saga / idempotency reference", example = "TRF-2026-000123") String reference,
        @Schema(description = "Paid expense ID", example = "1001") Long expenseId,
        @Schema(description = "Event the expense belongs to", example = "42") Long eventId,
        @Schema(description = "Snapshot of the expense title", example = "Venue rental") String expenseTitle,
        @Schema(description = "Amount paid in PHP", example = "1500.00") BigDecimal amount,
        @Schema(description = "Officer who was paid", example = "7") Long recipientId,
        @Schema(description = "Snapshot of the recipient's name", example = "Juan Dela Cruz") String recipientName,
        @Schema(description = "Finance head who disbursed", example = "9") Long disbursedById,
        @Schema(description = "Finance head's username", example = "finance.head") String disbursedByUsername,
        @Schema(description = "Saga status", example = "COMPLETED") TransferStatus status,
        @Schema(description = "Why the transfer failed, if it did", example = "expense-service unavailable") String failureReason,
        @Schema(description = "Whether an expense-side revert is still unconfirmed", example = "false") boolean revertPending,
        @Schema(description = "Creation time", example = "2026-12-02T10:15:30Z") Instant createdAt,
        @Schema(description = "Time the saga finished", example = "2026-12-02T10:16:00Z") Instant completedAt) {

    /**
     * Converts a ledger row to its public view.
     *
     * <p><b>Precondition:</b> t is non-null.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @param t entity to convert
     * @return the DTO
     */
    public static TransferRecordDTO from(TransferRecord t) {
        return new TransferRecordDTO(t.getId(), t.getReference(), t.getExpenseId(), t.getEventId(),
                t.getExpenseTitle(), t.getAmount(), t.getRecipientId(), t.getRecipientName(), t.getDisbursedById(),
                t.getDisbursedByUsername(), t.getStatus(), t.getFailureReason(), t.isRevertPending(),
                t.getCreatedAt(), t.getCompletedAt());
    }
}
