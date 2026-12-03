package com.fintech.orgwise.identity.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;
import java.util.Objects;

/**
 * Aggregate root of the Identity &amp; Access context: one officer account.
 *
 * <p>The password is stored only as a BCrypt hash. Role changes and deactivation go through
 * {@link #changeRole(Role)}, {@link #activate()} and {@link #deactivate()} so the entity keeps
 * its own invariants.</p>
 */
@Entity
@Table(name = "officers",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_officers_username", columnNames = "username"),
                @UniqueConstraint(name = "uk_officers_email", columnNames = "email")
        })
public class Officer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 30)
    private String username;

    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    @Column(name = "full_name", nullable = false, length = 100)
    private String fullName;

    @Column(nullable = false, length = 150)
    private String email;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Role role;

    @Column(nullable = false)
    private boolean active;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    /**
     * Required by JPA.
     *
     * <p><b>Precondition:</b> Called only by JPA when loading a row.</p>
     * <p><b>Postcondition:</b> An empty instance exists for JPA to populate.</p>
     */
    protected Officer() {
    }

    /**
     * Creates a new, active officer.
     *
     * <p><b>Precondition:</b> passwordHash is a BCrypt hash, not a raw password.</p>
     * <p><b>Postcondition:</b> The officer is active, with trimmed username, name and email, and
     * created and updated times set to now.</p>
     *
     * @param username     unique login name
     * @param passwordHash BCrypt hash, never the raw password
     * @param fullName     display name
     * @param email        unique email address
     * @param role         initial role
     * @throws IllegalArgumentException if any required value is missing
     */
    public Officer(String username, String passwordHash, String fullName, String email, Role role) {
        requireText(username, "Username");
        requireText(passwordHash, "Password hash");
        requireText(fullName, "Full name");
        requireText(email, "Email");
        if (role == null) {
            throw new IllegalArgumentException("Role is required");
        }
        this.username = username.trim();
        this.passwordHash = passwordHash;
        this.fullName = fullName.trim();
        this.email = email.trim();
        this.role = role;
        this.active = true;
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    /**
     * Changes the officer's role.
     *
     * <p><b>Precondition:</b> The caller has already checked the admin rules in OfficerService.</p>
     * <p><b>Postcondition:</b> getRole() returns the new role; the update time is refreshed on
     * save.</p>
     *
     * @param role new role
     * @throws IllegalArgumentException if the role is null
     */
    public void changeRole(Role role) {
        if (role == null) {
            throw new IllegalArgumentException("Role is required");
        }
        this.role = role;
    }

    /**
     * Marks the account as able to sign in.
     *
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> isActive() is true.</p>
     */
    public void activate() {
        this.active = true;
    }

    /**
     * Marks the account as unable to sign in. The row is kept for audit history.
     *
     * <p><b>Precondition:</b> The caller has already checked the admin rules in OfficerService.</p>
     * <p><b>Postcondition:</b> isActive() is false and the row is kept.</p>
     */
    public void deactivate() {
        this.active = false;
    }

    /**
     * Sets the audit timestamps before each insert or update.
     *
     * <p><b>Precondition:</b> Called by JPA before persisting or updating.</p>
     * <p><b>Postcondition:</b> updatedAt is now; createdAt is set if it was missing.</p>
     */
    @PrePersist
    @PreUpdate
    void touch() {
        Instant now = Instant.now();
        if (createdAt == null) {
            createdAt = now;
        }
        updatedAt = now;
    }

    /**
     * Rejects a missing or blank required value.
     *
     * <p><b>Precondition:</b> field is non-null.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @param value value to check
     * @param field field name used in the error message
     * @throws IllegalArgumentException if the value is null or blank
     */
    private static void requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " is required");
        }
    }

    /**
     * Returns the database identifier.
     *
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> No state changes; null until the officer is saved.</p>
     *
     * @return database identifier
     */
    public Long getId() {
        return id;
    }

    /**
     * Returns the unique login name.
     *
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @return unique login name
     */
    public String getUsername() {
        return username;
    }

    /**
     * Returns the stored BCrypt hash, used only for password checks.
     *
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @return BCrypt hash of the password
     */
    public String getPasswordHash() {
        return passwordHash;
    }

    /**
     * Returns the display name.
     *
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @return display name
     */
    public String getFullName() {
        return fullName;
    }

    /**
     * Returns the unique email address.
     *
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @return unique email address
     */
    public String getEmail() {
        return email;
    }

    /**
     * Returns the current role.
     *
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @return current role
     */
    public Role getRole() {
        return role;
    }

    /**
     * Tells whether the officer can sign in.
     *
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @return whether the account can sign in
     */
    public boolean isActive() {
        return active;
    }

    /**
     * Returns when the account was created.
     *
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @return when the account was created
     */
    public Instant getCreatedAt() {
        return createdAt;
    }

    /**
     * Returns when the account last changed.
     *
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @return when the account last changed
     */
    public Instant getUpdatedAt() {
        return updatedAt;
    }

    /**
     * Two officers are equal when they are the same saved row.
     *
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @param o object to compare
     * @return true if o is an Officer with the same non-null ID
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Officer other)) {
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
