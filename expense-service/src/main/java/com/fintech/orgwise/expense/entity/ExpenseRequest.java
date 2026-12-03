package com.fintech.orgwise.expense.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * An expense request and its approval history. Officers and events belong to other services,
 * so they are stored as IDs plus snapshot names instead of JPA relations.
 */
@Entity
@Table(name = "expense_requests", indexes = {
        @Index(name = "ix_expense_requester", columnList = "requesterUsername"),
        @Index(name = "ix_expense_event", columnList = "eventId"),
        @Index(name = "ix_expense_status", columnList = "status")})
public class ExpenseRequest {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(nullable = false)
    public Long requesterId;
    @Column(nullable = false, length = 60)
    public String requesterUsername;
    @Column(nullable = false, length = 120)
    public String requesterName;

    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 30)
    public ExpenseType type;
    @Column(nullable = false, length = 500)
    public String description;
    @Column(nullable = false, precision = 15, scale = 2)
    public BigDecimal amount;

    public Long eventId;

    @Enumerated(EnumType.STRING) @Column(length = 10)
    public ExpenseLevel level;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    public ApprovalStatus financeStatus = ApprovalStatus.PENDING;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    public ApprovalStatus operationsStatus = ApprovalStatus.NOT_REQUIRED;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    public ApprovalStatus presidentStatus = ApprovalStatus.NOT_REQUIRED;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 40)
    public ExpenseStatus status = ExpenseStatus.DRAFT;

    @Column(length = 60)
    public String financeApprover;
    public LocalDateTime financeDecidedAt;
    @Column(length = 500)
    public String financeComment;

    @Column(length = 60)
    public String operationsApprover;
    public LocalDateTime operationsDecidedAt;
    @Column(length = 500)
    public String operationsComment;

    @Column(length = 60)
    public String presidentApprover;
    public LocalDateTime presidentDecidedAt;
    @Column(length = 500)
    public String presidentComment;

    /** Treasury transfer that paid this expense; set only while DISBURSED. */
    @Column(length = 100)
    public String transferReference;

    @Column(nullable = false, updatable = false)
    public LocalDateTime createdAt;
    @Column(nullable = false)
    public LocalDateTime updatedAt;
    @Version
    public long version;

    /**
     * Sets both timestamps before the first insert.
     *
     * <p><b>Precondition:</b> Called by JPA before the first insert.</p>
     * <p><b>Postcondition:</b> createdAt and updatedAt are both now.</p>
     */
    @PrePersist
    public void onCreate() {
        createdAt = updatedAt = LocalDateTime.now();
    }

    /**
     * Refreshes the update timestamp.
     *
     * <p><b>Precondition:</b> Called by JPA before each update.</p>
     * <p><b>Postcondition:</b> updatedAt is now.</p>
     */
    @PreUpdate
    public void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
