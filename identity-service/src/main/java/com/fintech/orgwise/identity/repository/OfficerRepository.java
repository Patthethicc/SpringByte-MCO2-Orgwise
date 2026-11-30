package com.fintech.orgwise.identity.repository;

import com.fintech.orgwise.identity.entity.Officer;
import com.fintech.orgwise.identity.entity.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;

/** Persistence for officer accounts. All lookups by username/email are case-insensitive. */
public interface OfficerRepository extends JpaRepository<Officer, Long>, JpaSpecificationExecutor<Officer> {

    /**
     * @param username login name, any case
     * @return the officer if one exists
     */
    Optional<Officer> findByUsernameIgnoreCase(String username);

    /**
     * @param username login name, any case
     * @return {@code true} if the name is taken
     */
    boolean existsByUsernameIgnoreCase(String username);

    /**
     * @param email email address, any case
     * @return {@code true} if the address is taken
     */
    boolean existsByEmailIgnoreCase(String email);

    /**
     * @param role role to count
     * @return number of active officers with that role
     */
    long countByRoleAndActiveTrue(Role role);
}
