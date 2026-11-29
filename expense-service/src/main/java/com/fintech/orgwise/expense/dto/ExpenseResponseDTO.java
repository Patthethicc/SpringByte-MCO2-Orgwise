package com.fintech.orgwise.expense.dto;

import com.fintech.orgwise.expense.entity.*;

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
public record ExpenseResponseDTO(
        Long id, Long requesterId, String requester, String requesterName, ExpenseType type, String description,
        BigDecimal amount, Long eventId, ExpenseLevel level, ApprovalStatus financeStatus,
        ApprovalStatus operationsStatus, ApprovalStatus presidentStatus, ExpenseStatus status,
        String financeApprover, LocalDateTime financeDecidedAt, String financeComment,
        String operationsApprover, LocalDateTime operationsDecidedAt, String operationsComment,
        String presidentApprover, LocalDateTime presidentDecidedAt, String presidentComment,
        LocalDateTime createdAt) {

    /**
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
