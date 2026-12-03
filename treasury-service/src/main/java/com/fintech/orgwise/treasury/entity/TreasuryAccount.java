package com.fintech.orgwise.treasury.entity;

import com.fintech.orgwise.treasury.exception.InsufficientFundsException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

/**
 * Aggregate root holding the organisation's treasury balance.
 *
 * <p>All balance changes go through {@link #debit(BigDecimal)} and {@link #credit(BigDecimal)},
 * which enforce the invariant that the balance never becomes negative. Callers must load the
 * row with a {@code PESSIMISTIC_WRITE} lock (see
 * {@link com.fintech.orgwise.treasury.repository.TreasuryRepository#findByIdForUpdate(Long)})
 * so concurrent disbursements are serialised.</p>
 */
@Entity
@Table(name = "treasury_accounts")
public class TreasuryAccount {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal balance;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(nullable = false)
    private Instant updatedAt;

    /**
     * Required by JPA.
     *
     * <p><b>Precondition:</b> Called only by JPA when loading a row.</p>
     * <p><b>Postcondition:</b> An empty instance exists for JPA to populate.</p>
     */
    protected TreasuryAccount() {
    }

    /**
     * Creates a new treasury account.
     *
     * <p><b>Precondition:</b> name and currency are non-blank; openingBalance is zero or more.</p>
     * <p><b>Postcondition:</b> An unsaved account holds the opening balance.</p>
     *
     * @param name           display name, e.g. "Main Treasury"
     * @param openingBalance starting balance, must be zero or positive
     * @param currency       ISO-4217 currency code, e.g. "PHP"
     * @throws IllegalArgumentException if any argument is missing or the balance is negative
     */
    public TreasuryAccount(String name, BigDecimal openingBalance, String currency) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Treasury account name is required");
        }
        if (openingBalance == null || openingBalance.signum() < 0) {
            throw new IllegalArgumentException("Opening balance must be zero or positive");
        }
        if (currency == null || currency.isBlank()) {
            throw new IllegalArgumentException("Currency is required");
        }
        this.name = name;
        this.balance = openingBalance;
        this.currency = currency;
        this.updatedAt = Instant.now();
    }

    /**
     * Removes money from the treasury.
     *
     * <p><b>Precondition:</b> The account row is locked with PESSIMISTIC_WRITE in the current
     * transaction.</p>
     * <p><b>Postcondition:</b> The balance is lower by amount and is still zero or more; on failure
     * it is unchanged.</p>
     *
     * @param amount strictly positive amount to remove
     * @throws IllegalArgumentException   if the amount is null, zero or negative
     * @throws InsufficientFundsException if the balance is lower than the amount
     */
    public void debit(BigDecimal amount) {
        requirePositive(amount);
        if (balance.compareTo(amount) < 0) {
            throw new InsufficientFundsException(balance, amount);
        }
        balance = balance.subtract(amount);
    }

    /**
     * Adds money to the treasury (used by the compensating transaction).
     *
     * <p><b>Precondition:</b> The account row is locked with PESSIMISTIC_WRITE in the current
     * transaction.</p>
     * <p><b>Postcondition:</b> The balance is higher by amount.</p>
     *
     * @param amount strictly positive amount to add
     * @throws IllegalArgumentException if the amount is null, zero or negative
     */
    public void credit(BigDecimal amount) {
        requirePositive(amount);
        balance = balance.add(amount);
    }

    /**
     * Rejects an amount that is not strictly positive.
     *
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @param amount amount to check
     * @throws IllegalArgumentException if the amount is null, zero or negative
     */
    private static void requirePositive(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException("Amount must be greater than zero");
        }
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
     * Returns the account's display name.
     *
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @return display name of the account
     */
    public String getName() {
        return name;
    }

    /**
     * Returns the current balance.
     *
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @return current balance
     */
    public BigDecimal getBalance() {
        return balance;
    }

    /**
     * Returns the ISO-4217 currency code.
     *
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @return ISO-4217 currency code
     */
    public String getCurrency() {
        return currency;
    }

    /**
     * Returns when the account last changed.
     *
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @return time of the last change
     */
    public Instant getUpdatedAt() {
        return updatedAt;
    }

    /**
     * Two accounts are equal when they are the same saved row.
     *
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @param o object to compare
     * @return true if o is a TreasuryAccount with the same non-null ID
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof TreasuryAccount other)) {
            return false;
        }
        return id != null && Objects.equals(id, other.id);
    }

    /**
     * Returns a hash that stays stable before and after the entity is saved.
     *
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @return the class's hash code
     */
    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
