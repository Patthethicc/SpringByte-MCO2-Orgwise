package com.fintech.orgwise.expense.dto;

import com.fintech.orgwise.expense.entity.*;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

/**
 * Internal view of an expense; see docs/internal-api-contracts.md.
 *
 * @param id ID
 * @param title same as description
 * @param description purpose
 * @param amount amount in PHP
 * @param status current status
 * @param type expense kind
 * @param level MINOR or MAJOR, may be null
 * @param requesterId requester officer ID
 * @param requesterUsername requester username
 * @param requesterName requester display name
 * @param eventId linked event ID, may be null
 * @param transferReference paying transfer, may be null
 */
@Schema(description = "Internal expense snapshot returned to treasury-service")
public record ExpenseSnapshotDTO(
        @Schema(description = "Expense ID", example = "1001") Long id,
        @Schema(description = "Shortened expense title", example = "Venue rental") String title,
        @Schema(description = "Full purpose of the expense", example = "Venue rental") String description,
        @Schema(description = "Amount in PHP", example = "1500.00") BigDecimal amount,
        @Schema(description = "Current expense status", example = "APPROVED") ExpenseStatus status,
        @Schema(description = "Expense kind", example = "EVENT") ExpenseType type,
        @Schema(description = "MINOR or MAJOR", example = "MINOR") ExpenseLevel level,
        @Schema(description = "Requester officer ID", example = "7") Long requesterId,
        @Schema(description = "Requester username", example = "j.dela.cruz") String requesterUsername,
        @Schema(description = "Requester display name", example = "Juan Dela Cruz") String requesterName,
        @Schema(description = "Linked event ID", example = "42") Long eventId,
        @Schema(description = "Reference of the transfer that disbursed it", example = "TRF-2026-000123") String transferReference) {

    /** treasury-service stores at most this many characters of the title. */
    public static final int TITLE_LIMIT = 200;
    /** treasury-service stores at most this many characters of the requester's name. */
    public static final int NAME_LIMIT = 100;

    /**
     * Shortens text to fit a treasury column, ending with an ellipsis and never splitting a
     * surrogate pair.
     *
     * <p><b>Precondition:</b> limit is at least 2.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @param text text to shorten, may be null
     * @param limit maximum length, at least 2
     * @return the text unchanged if it fits, otherwise a shortened copy no longer than limit
     */
    private static String shorten(String text, int limit) {
        if (text == null || text.length() <= limit) {
            return text;
        }
        int end = Character.isHighSurrogate(text.charAt(limit - 2)) ? limit - 2 : limit - 1;
        return text.substring(0, end) + "\u2026";
    }

    /**
     * Converts an expense entity to the internal snapshot sent to treasury-service.
     *
     * <p><b>Precondition:</b> e is non-null.</p>
     * <p><b>Postcondition:</b> No state changes; the title and requester name fit treasury's column
     * limits.</p>
     *
     * @param e entity to copy
     * @return its internal view
     */
    public static ExpenseSnapshotDTO from(ExpenseRequest e) {
        return new ExpenseSnapshotDTO(e.id, shorten(e.description, TITLE_LIMIT), e.description, e.amount, e.status, e.type, e.level,
                e.requesterId, e.requesterUsername, shorten(e.requesterName, NAME_LIMIT), e.eventId, e.transferReference);
    }
}
