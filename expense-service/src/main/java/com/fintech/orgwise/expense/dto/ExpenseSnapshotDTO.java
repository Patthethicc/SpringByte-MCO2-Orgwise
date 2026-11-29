package com.fintech.orgwise.expense.dto;

import com.fintech.orgwise.expense.entity.*;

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
public record ExpenseSnapshotDTO(Long id, String title, String description, BigDecimal amount, ExpenseStatus status,
                                 ExpenseType type, ExpenseLevel level, Long requesterId, String requesterUsername,
                                 String requesterName, Long eventId, String transferReference) {

    /** treasury-service stores at most this many characters of the title. */
    public static final int TITLE_LIMIT = 200;
    /** treasury-service stores at most this many characters of the requester's name. */
    public static final int NAME_LIMIT = 100;

    private static String shorten(String text, int limit) {
        if (text == null || text.length() <= limit) {
            return text;
        }
        int end = Character.isHighSurrogate(text.charAt(limit - 2)) ? limit - 2 : limit - 1;
        return text.substring(0, end) + "\u2026";
    }

    /**
     * @param e entity to copy
     * @return its internal view
     */
    public static ExpenseSnapshotDTO from(ExpenseRequest e) {
        return new ExpenseSnapshotDTO(e.id, shorten(e.description, TITLE_LIMIT), e.description, e.amount, e.status, e.type, e.level,
                e.requesterId, e.requesterUsername, shorten(e.requesterName, NAME_LIMIT), e.eventId, e.transferReference);
    }
}
