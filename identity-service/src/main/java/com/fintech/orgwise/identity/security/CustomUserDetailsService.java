package com.fintech.orgwise.identity.security;

import com.fintech.orgwise.identity.entity.Officer;
import com.fintech.orgwise.identity.repository.OfficerRepository;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Loads an officer for password checking. Authorities use the {@code ROLE_} prefix expected by
 * {@code hasRole(...)}, and a deactivated officer is reported as disabled.
 */
@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final OfficerRepository officerRepository;

    /**
     * @param officerRepository officer persistence
     */
    public CustomUserDetailsService(OfficerRepository officerRepository) {
        this.officerRepository = officerRepository;
    }

    /**
     * @param username login name, any case
     * @return Spring Security user with the officer's role
     * @throws UsernameNotFoundException if no officer has that username
     */
    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) {
        Officer officer = officerRepository.findByUsernameIgnoreCase(username)
                .orElseThrow(() -> new UsernameNotFoundException("No officer with username " + username));
        return User.withUsername(officer.getUsername())
                .password(officer.getPasswordHash())
                .authorities("ROLE_" + officer.getRole().name())
                .disabled(!officer.isActive())
                .build();
    }
}
