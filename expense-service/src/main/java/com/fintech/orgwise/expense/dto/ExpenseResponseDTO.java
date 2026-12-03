package com.fintech.orgwise.expense.dto;

import com.fintech.orgwise.expense.entity.*;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * An expense with its approval history, as shown to users.
 *
 * @param id ID
 * @param requesterId requester officer ID
 * @param requester requester username
 * @param requesterName requester display name
 * @param type expense kind
 * @param description purpose
 * @param amount amount in PHP
 * @param eventId linked event ID, may be null
 * @param level MINOR or MAJOR, may be null
 * @param financeStatus finance stage state
 * @param operationsStatus operations stage state
 * @param presidentStatus president stage state
 * @param status current status
 * @param financeApprover finance approver username
 * @param financeDecidedAt finance decision time
 * @param financeComment finance comment
 * @param operationsApprover operations approver username
 * @param operationsDecidedAt operations decision time
 * @param operationsComment operations comment
 * @param presidentApprover president approver username
 * @param presidentDecidedAt president decision time
 * @param presidentComment president comment
 * @param createdAt creation time
 */
@Schema(description = "An expense with its approval history, as shown to users")
public record ExpenseResponseDTO(
        @Schema(description = "Expense ID", example = "1001") Long id,
        @Schema(description = "Requester officer ID", example = "7") Long requesterId,
        @Schema(description = "Requester username", example = "j.dela.cruz") String requester,
        @Schema(description = "Requester display name", example = "Juan Dela Cruz") String requesterName,
        @Schema(description = "Expense kind", example = "EVENT") ExpenseType type,
        @Schema(description = "Purpose of the expense", example = "Venue rental") String description,
        @Schema(description = "Amount in PHP", example = "1500.00") BigDecimal amount,
        @Schema(description = "Linked event ID", example = "42") Long eventId,
        @Schema(description = "MINOR or MAJOR") ExpenseLevel level,
        @Schema(description = "Finance stage state") ApprovalStatus financeStatus,
        @Schema(description = "Operations stage state") ApprovalStatus operationsStatus,
        @Schema(description = "President stage state") ApprovalStatus presidentStatus,
        @Schema(description = "Current expense status") ExpenseStatus status,
        @Schema(description = "Finance approver username", example = "finance.head") String financeApprover,
        @Schema(description = "Finance decision time", example = "2026-12-02T10:15:30") LocalDateTime financeDecidedAt,
        @Schema(description = "Finance reviewer comment") String financeComment,
        @Schema(description = "Operations approver username", example = "operations.head") String operationsApprover,
        @Schema(description = "Operations decision time", example = "2026-12-02T11:00:00") LocalDateTime operationsDecidedAt,
        @Schema(description = "Operations reviewer comment") String operationsComment,
        @Schema(description = "President approver username", example = "president") String presidentApprover,
        @Schema(description = "President decision time", example = "2026-12-02T12:00:00") LocalDateTime presidentDecidedAt,
        @Schema(description = "President reviewer comment") String presidentComment,
        @Schema(description = "Creation time", example = "2026-12-01T09:00:00") LocalDateTime createdAt) {

    /**
     * Converts an expense entity to the view shown to users.
     *
     * <p><b>Precondition:</b> e is non-null.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @param e entity to copy
     * @return its view
     */
    public static ExpenseResponseDTO from(ExpenseRequest e) {
        return new ExpenseResponseDTO(e.id, e.requesterId, e.requesterUsername, e.requesterName, e.type,
                e.description, e.amount, e.eventId, e.level, e.financeStatus, e.operationsStatus,
                e.presidentStatus, e.status, e.financeApprover, e.financeDecidedAt, e.financeComment,
                e.operationsApprover, e.operationsDecidedAt, e.operationsComment, e.presidentApprover,
                e.presidentDecidedAt, e.presidentComment, e.createdAt);
    }
}
