package com.fintech.orgwise.treasury.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * One row of the append-only treasury ledger: a single attempt to pay out one expense.
 *
 * <p>Cross-context data is held as ID references plus snapshot fields (RFC-001 section 4):
 * {@code expenseId}, {@code eventId} and {@code recipientId} point at other services, while
 * {@code recipientName} and {@code expenseTitle} are copied at disbursement time so the
 * ledger stays readable even when those services are down.</p>
 *
 * <p>Rows are never deleted. A failed attempt stays as {@link TransferStatus#FAILED}, and a
 * retry creates a new row with a new {@link #getReference() reference}.</p>
 */
@Entity
@Table(name = "transfer_records", indexes = {
        @Index(name = "idx_transfer_expense", columnList = "expenseId"),
        @Index(name = "idx_transfer_recipient", columnList = "recipientId"),
        @Index(name = "idx_transfer_status", columnList = "status")
})
public class TransferRecord {

    /** Longest failure reason kept on the row. */
    public static final int MAX_REASON_LENGTH = 500;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, updatable = false, length = 36)
    private String reference;

    @Column(nullable = false, updatable = false)
    private Long expenseId;

    @Column(updatable = false)
    private Long eventId;

    @Column(length = 200, updatable = false)
    private String expenseTitle;

    @Column(nullable = false, precision = 15, scale = 2, updatable = false)
    private BigDecimal amount;

    @Column(updatable = false)
    private Long recipientId;

    @Column(length = 100, updatable = false)
    private String recipientName;

    @Column(updatable = false)
    private Long disbursedById;

    @Column(nullable = false, length = 100, updatable = false)
    private String disbursedByUsername;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TransferStatus status;

    @Column(length = MAX_REASON_LENGTH)
    private String failureReason;

    /** True when compensation could not confirm that expense-service reverted its side. */
    @Column(nullable = false)
    private boolean revertPending;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    private Instant completedAt;

    /**
     * Required by JPA.
     *
     * <p><b>Precondition:</b> Called only by JPA when loading a row.</p>
     * <p><b>Postcondition:</b> An empty instance exists for JPA to populate.</p>
     */
    protected TransferRecord() {
    }

    /**
     * Creates a new PENDING transfer from a builder.
     *
     * <p><b>Precondition:</b> b is non-null.</p>
     * <p><b>Postcondition:</b> The transfer is PENDING with a new random reference and creation
     * time now.</p>
     *
     * @param b builder holding the transfer's values
     * @throws IllegalArgumentException if the expense ID or disbursing username is missing or the
     *     amount is not positive
     */
    private TransferRecord(Builder b) {
        if (b.expenseId == null) {
            throw new IllegalArgumentException("expenseId is required");
        }
        if (b.amount == null || b.amount.signum() <= 0) {
            throw new IllegalArgumentException("Transfer amount must be greater than zero");
        }
        if (b.disbursedByUsername == null || b.disbursedByUsername.isBlank()) {
            throw new IllegalArgumentException("disbursedByUsername is required");
        }
        this.reference = UUID.randomUUID().toString();
        this.expenseId = b.expenseId;
        this.eventId = b.eventId;
        this.expenseTitle = b.expenseTitle;
        this.amount = b.amount;
        this.recipientId = b.recipientId;
        this.recipientName = b.recipientName;
        this.disbursedById = b.disbursedById;
        this.disbursedByUsername = b.disbursedByUsername;
        this.status = TransferStatus.PENDING;
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    /**
     * Starts building a new {@link TransferStatus#PENDING} transfer.
     *
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> Returns a new empty builder; no state changes.</p>
     *
     * @return a fresh builder
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Marks the saga as finished successfully. Calling it on a completed transfer does nothing.
     *
     * <p><b>Precondition:</b> The transfer is PENDING or already COMPLETED, and expense-service
     * confirmed step 2.</p>
     * <p><b>Postcondition:</b> The transfer is COMPLETED with a completion time.</p>
     *
     * @throws IllegalStateException if the transfer already failed
     */
    public void markCompleted() {
        if (status == TransferStatus.COMPLETED) {
            return;
        }
        if (status != TransferStatus.PENDING) {
            throw new IllegalStateException("Only a PENDING transfer can be completed, but " + reference + " is " + status);
        }
        status = TransferStatus.COMPLETED;
        completedAt = Instant.now();
    }

    /**
     * Marks the saga as compensated. Calling it on a failed transfer does nothing.
     *
     * <p><b>Precondition:</b> The transfer is PENDING or already FAILED, and its amount has been
     * refunded.</p>
     * <p><b>Postcondition:</b> The transfer is FAILED with a reason, a completion time and the
     * given revertPending flag.</p>
     *
     * @param reason        why the transfer failed (truncated to {@value #MAX_REASON_LENGTH} chars)
     * @param revertPending {@code true} if expense-service still has to confirm its revert
     * @throws IllegalStateException if the transfer already completed
     */
    public void markFailed(String reason, boolean revertPending) {
        if (status == TransferStatus.FAILED) {
            return;
        }
        if (status != TransferStatus.PENDING) {
            throw new IllegalStateException("Only a PENDING transfer can fail, but " + reference + " is " + status);
        }
        status = TransferStatus.FAILED;
        failureReason = truncate(reason);
        this.revertPending = revertPending;
        completedAt = Instant.now();
    }

    /**
     * Records that expense-service confirmed the revert of a failed transfer.
     *
     * <p><b>Precondition:</b> The transfer is FAILED and expense-service confirmed the revert.</p>
     * <p><b>Postcondition:</b> revertPending is false.</p>
     *
     * @throws IllegalStateException if the transfer is not {@link TransferStatus#FAILED}
     */
    public void confirmRevert() {
        if (status != TransferStatus.FAILED) {
            throw new IllegalStateException("Only a FAILED transfer can have its revert confirmed");
        }
        revertPending = false;
    }

    /**
     * Fits a failure reason into its column.
     *
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @param reason the reason, may be null
     * @return the reason cut to the maximum length, or "Unknown failure" if blank
     */
    private static String truncate(String reason) {
        if (reason == null || reason.isBlank()) {
            return "Unknown failure";
        }
        return reason.length() <= MAX_REASON_LENGTH ? reason : reason.substring(0, MAX_REASON_LENGTH);
    }

    /**
     * Refreshes the update time before each insert or update.
     *
     * <p><b>Precondition:</b> Called by JPA.</p>
     * <p><b>Postcondition:</b> updatedAt is now.</p>
     */
    @PrePersist
    @PreUpdate
    void touch() {
        updatedAt = Instant.now();
    }

    /**
     * Returns the database identifier.
     *
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @return database identifier
     */
    public Long getId() {
        return id;
    }

    /**
     * Returns the transfer reference, which is also the idempotency key sent to expense-service.
     *
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @return unique, idempotency key shared with expense-service
     */
    public String getReference() {
        return reference;
    }

    /**
     * Returns the paid expense's ID.
     *
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @return ID of the expense in expense-service
     */
    public Long getExpenseId() {
        return expenseId;
    }

    /**
     * Returns the event the expense belongs to.
     *
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @return ID of the event in event-service, or {@code null}
     */
    public Long getEventId() {
        return eventId;
    }

    /**
     * Returns the expense title copied at disbursement time.
     *
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @return snapshot of the expense title
     */
    public String getExpenseTitle() {
        return expenseTitle;
    }

    /**
     * Returns the amount paid out.
     *
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @return amount paid out
     */
    public BigDecimal getAmount() {
        return amount;
    }

    /**
     * Returns the officer ID of the person paid.
     *
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @return officer ID of the requester being paid
     */
    public Long getRecipientId() {
        return recipientId;
    }

    /**
     * Returns the recipient's name copied at disbursement time.
     *
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @return snapshot of the requester's name
     */
    public String getRecipientName() {
        return recipientName;
    }

    /**
     * Returns the officer ID of the finance head who disbursed.
     *
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @return officer ID of the finance head who disbursed
     */
    public Long getDisbursedById() {
        return disbursedById;
    }

    /**
     * Returns the username of the finance head who disbursed.
     *
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @return username of the finance head who disbursed
     */
    public String getDisbursedByUsername() {
        return disbursedByUsername;
    }

    /**
     * Returns the saga status.
     *
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @return current saga status
     */
    public TransferStatus getStatus() {
        return status;
    }

    /**
     * Returns why the transfer failed.
     *
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @return failure reason, or {@code null} if not failed
     */
    public String getFailureReason() {
        return failureReason;
    }

    /**
     * Tells whether expense-service still has to confirm its revert.
     *
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @return whether an expense-side revert still has to be confirmed
     */
    public boolean isRevertPending() {
        return revertPending;
    }

    /**
     * Returns when the transfer was created.
     *
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @return creation time
     */
    public Instant getCreatedAt() {
        return createdAt;
    }

    /**
     * Returns when the transfer last changed.
     *
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @return last update time
     */
    public Instant getUpdatedAt() {
        return updatedAt;
    }

    /**
     * Returns when the saga finished.
     *
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @return time the saga finished (completed or failed), or {@code null}
     */
    public Instant getCompletedAt() {
        return completedAt;
    }

    /**
     * Two transfers are equal when they have the same reference.
     *
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @param o object to compare
     * @return true if o is a TransferRecord with the same reference
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof TransferRecord other)) {
            return false;
        }
        return Objects.equals(reference, other.reference);
    }

    /**
     * Returns a hash based on the reference.
     *
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @return the reference's hash code
     */
    @Override
    public int hashCode() {
        return Objects.hashCode(reference);
    }

    /** Fluent builder for new transfers; every built transfer starts as {@link TransferStatus#PENDING}. */
    public static final class Builder {
        private Long expenseId;
        private Long eventId;
        private String expenseTitle;
        private BigDecimal amount;
        private Long recipientId;
        private String recipientName;
        private Long disbursedById;
        private String disbursedByUsername;

        /**
         * Creates an empty builder; use TransferRecord.builder().
         *
         * <p><b>Precondition:</b> None.</p>
         * <p><b>Postcondition:</b> All fields are unset.</p>
         */
        private Builder() {
        }

        /**
         * Sets the expense being paid.
         *
         * <p><b>Precondition:</b> v is non-null before build() is called.</p>
         * <p><b>Postcondition:</b> The builder holds the value.</p>
         *
         * @param v expense ID
         * @return this builder
         */
        public Builder expenseId(Long v) {
            this.expenseId = v;
            return this;
        }

        /**
         * Sets the event the expense belongs to.
         *
         * <p><b>Precondition:</b> None; v may be null.</p>
         * <p><b>Postcondition:</b> The builder holds the value.</p>
         *
         * @param v event ID
         * @return this builder
         */
        public Builder eventId(Long v) {
            this.eventId = v;
            return this;
        }

        /**
         * Sets the expense title snapshot.
         *
         * <p><b>Precondition:</b> v is at most 200 characters.</p>
         * <p><b>Postcondition:</b> The builder holds the value.</p>
         *
         * @param v expense title snapshot
         * @return this builder
         */
        public Builder expenseTitle(String v) {
            this.expenseTitle = v;
            return this;
        }

        /**
         * Sets the amount to pay.
         *
         * <p><b>Precondition:</b> v is positive before build() is called.</p>
         * <p><b>Postcondition:</b> The builder holds the value.</p>
         *
         * @param v amount
         * @return this builder
         */
        public Builder amount(BigDecimal v) {
            this.amount = v;
            return this;
        }

        /**
         * Sets the officer being paid.
         *
         * <p><b>Precondition:</b> None.</p>
         * <p><b>Postcondition:</b> The builder holds the value.</p>
         *
         * @param v recipient officer ID
         * @return this builder
         */
        public Builder recipientId(Long v) {
            this.recipientId = v;
            return this;
        }

        /**
         * Sets the recipient name snapshot.
         *
         * <p><b>Precondition:</b> v is at most 100 characters.</p>
         * <p><b>Postcondition:</b> The builder holds the value.</p>
         *
         * @param v recipient name snapshot
         * @return this builder
         */
        public Builder recipientName(String v) {
            this.recipientName = v;
            return this;
        }

        /**
         * Sets the disbursing officer's ID.
         *
         * <p><b>Precondition:</b> None; v is null for system calls.</p>
         * <p><b>Postcondition:</b> The builder holds the value.</p>
         *
         * @param v disbursing officer ID
         * @return this builder
         */
        public Builder disbursedById(Long v) {
            this.disbursedById = v;
            return this;
        }

        /**
         * Sets the disbursing officer's username.
         *
         * <p><b>Precondition:</b> v is non-blank before build() is called.</p>
         * <p><b>Postcondition:</b> The builder holds the value.</p>
         *
         * @param v disbursing officer username
         * @return this builder
         */
        public Builder disbursedByUsername(String v) {
            this.disbursedByUsername = v;
            return this;
        }

        /**
         * Builds the transfer.
         *
         * <p><b>Precondition:</b> The expense ID, a positive amount and the disbursing username are
         * set.</p>
         * <p><b>Postcondition:</b> Returns a new, unsaved PENDING transfer; the builder is
         * unchanged.</p>
         *
         * @return a new PENDING transfer with a random reference
         * @throws IllegalArgumentException if required fields are missing or the amount is not positive
         */
        public TransferRecord build() {
            return new TransferRecord(this);
        }
    }
}
