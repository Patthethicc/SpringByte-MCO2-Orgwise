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
     * <p><b>Precondition:</b> All arguments are non-null.</p>
     * <p><b>Postcondition:</b> The service is ready to register and sign in officers.</p>
     *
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
     * <p><b>Precondition:</b> request passed bean validation.</p>
     * <p><b>Postcondition:</b> An active ASSOCIATE with a lower-cased username and email and a
     * BCrypt password is saved, and a token for it is returned.</p>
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
     * <p><b>Precondition:</b> request passed bean validation.</p>
     * <p><b>Postcondition:</b> No state changes; a token is returned only for an active officer
     * with the right password.</p>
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
     * Returns the officer identified by a token's subject.
     *
     * <p><b>Precondition:</b> username is the subject of a validated token.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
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

    /**
     * Signs a token for an officer and wraps it with the officer's data.
     *
     * <p><b>Precondition:</b> officer is saved and has an ID.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @param officer saved officer to sign in
     * @return the token, its type and lifetime, and the officer
     */
    private LoginResponseDTO issueToken(Officer officer) {
        String token = jwtUtil.generateToken(officer.getUsername(), officer.getRole().name(), officer.getId());
        return new LoginResponseDTO(token, "Bearer", jwtUtil.defaultTtl().toSeconds(), OfficerDTO.from(officer));
    }

    /**
     * Trims and lower-cases a username so uniqueness checks ignore case and spacing.
     *
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @param username raw username, may be null
     * @return the normalised username, or an empty string for null
     */
    private static String normaliseUsername(String username) {
        return username == null ? "" : username.trim().toLowerCase(Locale.ROOT);
    }

    /**
     * Trims and lower-cases an email address so uniqueness checks ignore case and spacing.
     *
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @param email raw email, may be null
     * @return the normalised email, or an empty string for null
     */
    private static String normaliseEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }
}
