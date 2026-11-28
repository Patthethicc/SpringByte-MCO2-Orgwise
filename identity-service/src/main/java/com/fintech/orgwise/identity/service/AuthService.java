package com.fintech.orgwise.identity.service;

import com.fintech.orgwise.common.exception.BusinessRuleException;
import com.fintech.orgwise.common.exception.ResourceNotFoundException;
import com.fintech.orgwise.common.security.JwtUtil;
import com.fintech.orgwise.identity.dto.LoginRequestDTO;
import com.fintech.orgwise.identity.dto.LoginResponseDTO;
import com.fintech.orgwise.identity.dto.OfficerDTO;
import com.fintech.orgwise.identity.dto.RegisterRequestDTO;
import com.fintech.orgwise.identity.entity.Officer;
import com.fintech.orgwise.identity.entity.Role;
import com.fintech.orgwise.identity.repository.OfficerRepository;
import com.fintech.orgwise.identity.security.CustomUserDetailsService;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

/**
 * Registration, login and JWT issuance. Identity is the only service that signs tokens.
 */
@Service
public class AuthService {

    private final OfficerRepository officerRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final CustomUserDetailsService userDetailsService;

    /**
     * @param officerRepository officer persistence
     * @param passwordEncoder   BCrypt encoder
     * @param jwtUtil           token issuer
     * @param userDetailsService loads the account for password checking
     */
    public AuthService(OfficerRepository officerRepository, PasswordEncoder passwordEncoder, JwtUtil jwtUtil,
                       CustomUserDetailsService userDetailsService) {
        this.officerRepository = officerRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
        this.userDetailsService = userDetailsService;
    }

    /**
     * Creates an {@code ASSOCIATE} account and signs the new officer in.
     *
     * @param request registration data
     * @return a JWT plus the created officer
     * @throws BusinessRuleException if the username or email is already taken
     */
    @Transactional
    public LoginResponseDTO register(RegisterRequestDTO request) {
        String username = normaliseUsername(request.username());
        String email = normaliseEmail(request.email());
        if (officerRepository.existsByUsernameIgnoreCase(username)) {
            throw new BusinessRuleException("Username '" + username + "' is already taken");
        }
        if (officerRepository.existsByEmailIgnoreCase(email)) {
            throw new BusinessRuleException("Email '" + email + "' is already registered");
        }
        Officer officer = new Officer(username, passwordEncoder.encode(request.password()),
                request.fullName(), email, Role.ASSOCIATE);
        return issueToken(officerRepository.save(officer));
    }

    /**
     * Verifies the password and signs the officer in.
     *
     * @param request username and raw password
     * @return a JWT plus the officer
     * @throws BadCredentialsException if the username does not exist or the password is wrong
     * @throws DisabledException       if the account has been deactivated
     */
    @Transactional(readOnly = true)
    public LoginResponseDTO login(LoginRequestDTO request) {
        UserDetails details;
        try {
            details = userDetailsService.loadUserByUsername(request.username());
        } catch (UsernameNotFoundException e) {
            throw new BadCredentialsException("Invalid username or password");
        }
        if (!passwordEncoder.matches(request.password(), details.getPassword())) {
            throw new BadCredentialsException("Invalid username or password");
        }
        if (!details.isEnabled()) {
            throw new DisabledException("This account has been deactivated");
        }
        Officer officer = officerRepository.findByUsernameIgnoreCase(details.getUsername())
                .orElseThrow(() -> new BadCredentialsException("Invalid username or password"));
        return issueToken(officer);
    }

    /**
     * @param username JWT subject
     * @return the signed-in officer
     * @throws ResourceNotFoundException if the account disappeared after the token was issued
     */
    @Transactional(readOnly = true)
    public OfficerDTO current(String username) {
        Officer officer = officerRepository.findByUsernameIgnoreCase(username)
                .orElseThrow(() -> new ResourceNotFoundException("Officer '" + username + "' not found"));
        return OfficerDTO.from(officer);
    }

    private LoginResponseDTO issueToken(Officer officer) {
        String token = jwtUtil.generateToken(officer.getUsername(), officer.getRole().name(), officer.getId());
        return new LoginResponseDTO(token, "Bearer", jwtUtil.defaultTtl().toSeconds(), OfficerDTO.from(officer));
    }

    private static String normaliseUsername(String username) {
        return username == null ? "" : username.trim().toLowerCase(Locale.ROOT);
    }

    private static String normaliseEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }
}
