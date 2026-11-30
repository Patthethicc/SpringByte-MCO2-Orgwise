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

    /** Required by JPA. */
    protected Officer() {
    }

    /**
     * Creates a new, active officer.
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
     * @param role new role
     * @throws IllegalArgumentException if the role is null
     */
    public void changeRole(Role role) {
        if (role == null) {
            throw new IllegalArgumentException("Role is required");
        }
        this.role = role;
    }

    /** Marks the account as able to sign in. */
    public void activate() {
        this.active = true;
    }

    /** Marks the account as unable to sign in. The row is kept for audit history. */
    public void deactivate() {
        this.active = false;
    }

    @PrePersist
    @PreUpdate
    void touch() {
        Instant now = Instant.now();
        if (createdAt == null) {
            createdAt = now;
        }
        updatedAt = now;
    }

    private static void requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " is required");
        }
    }

    /** @return database identifier */
    public Long getId() {
        return id;
    }

    /** @return unique login name */
    public String getUsername() {
        return username;
    }

    /** @return BCrypt hash of the password */
    public String getPasswordHash() {
        return passwordHash;
    }

    /** @return display name */
    public String getFullName() {
        return fullName;
    }

    /** @return unique email address */
    public String getEmail() {
        return email;
    }

    /** @return current role */
    public Role getRole() {
        return role;
    }

    /** @return whether the account can sign in */
    public boolean isActive() {
        return active;
    }

    /** @return when the account was created */
    public Instant getCreatedAt() {
        return createdAt;
    }

    /** @return when the account last changed */
    public Instant getUpdatedAt() {
        return updatedAt;
    }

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

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
