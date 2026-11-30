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
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Duration;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AuthServiceTest {

    private final OfficerRepository repository = mock(OfficerRepository.class);
    private final PasswordEncoder encoder = mock(PasswordEncoder.class);
    private final CustomUserDetailsService userDetailsService = mock(CustomUserDetailsService.class);
    private final JwtUtil jwtUtil = new JwtUtil(
            "dGVzdC1vbmx5LXNlY3JldC1mb3ItaWRlbnRpdHktc2VydmljZS10ZXN0cyEhIQ==",
            Duration.ofHours(1), Duration.ofMinutes(5));
    private final AuthService service = new AuthService(repository, encoder, jwtUtil, userDetailsService);

    private static Officer officer(long id, String username, Role role, boolean active) {
        Officer officer = new Officer(username, "hash", "Ana Reyes", username + "@example.com", role);
        ReflectionTestUtils.setField(officer, "id", id);
        if (!active) {
            officer.deactivate();
        }
        return officer;
    }

    @Test
    void registerNormalisesAndIssuesAnAssociateToken() {
        when(repository.existsByUsernameIgnoreCase("ana.reyes")).thenReturn(false);
        when(repository.existsByEmailIgnoreCase("ana@example.com")).thenReturn(false);
        when(encoder.encode("Password1!")).thenReturn("bcrypt");
        when(repository.save(any(Officer.class))).thenAnswer(invocation -> {
            Officer saved = invocation.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 9L);
            return saved;
        });

        LoginResponseDTO response = service.register(
                new RegisterRequestDTO(" Ana.Reyes ", "Password1!", " Ana Reyes ", " ANA@Example.com "));

        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.officer().username()).isEqualTo("ana.reyes");
        assertThat(response.officer().email()).isEqualTo("ana@example.com");
        assertThat(response.officer().role()).isEqualTo(Role.ASSOCIATE);
        assertThat(response.expiresInSeconds()).isEqualTo(3600);
        assertThat(jwtUtil.parse(response.token()).role()).isEqualTo("ASSOCIATE");
        assertThat(jwtUtil.parse(response.token()).officerId()).isEqualTo(9L);
        verify(repository).save(any(Officer.class));
    }

    @Test
    void registerRejectsATakenUsername() {
        when(repository.existsByUsernameIgnoreCase("ana")).thenReturn(true);

        assertThatThrownBy(() -> service.register(
                new RegisterRequestDTO("ana", "Password1!", "Ana", "ana@example.com")))
                .isInstanceOf(BusinessRuleException.class).hasMessageContaining("already taken");
        verify(repository, never()).save(any());
    }

    @Test
    void registerRejectsATakenEmail() {
        when(repository.existsByUsernameIgnoreCase("ana")).thenReturn(false);
        when(repository.existsByEmailIgnoreCase("ana@example.com")).thenReturn(true);

        assertThatThrownBy(() -> service.register(
                new RegisterRequestDTO("ana", "Password1!", "Ana", "ana@example.com")))
                .isInstanceOf(BusinessRuleException.class).hasMessageContaining("already registered");
        verify(repository, never()).save(any());
    }

    @Test
    void loginIssuesATokenForCorrectCredentials() {
        Officer officer = officer(7L, "ana", Role.FINANCE_HEAD, true);
        when(userDetailsService.loadUserByUsername("ana")).thenReturn(
                User.withUsername("ana").password("hash").authorities("ROLE_FINANCE_HEAD").build());
        when(encoder.matches("Password1!", "hash")).thenReturn(true);
        when(repository.findByUsernameIgnoreCase("ana")).thenReturn(Optional.of(officer));

        LoginResponseDTO response = service.login(new LoginRequestDTO("ana", "Password1!"));

        assertThat(response.officer().id()).isEqualTo(7L);
        assertThat(jwtUtil.parse(response.token())).isEqualTo(
                new com.fintech.orgwise.common.security.JwtPrincipal(7L, "ana", "FINANCE_HEAD"));
    }

    @Test
    void loginRejectsAnUnknownUsername() {
        when(userDetailsService.loadUserByUsername("nobody"))
                .thenThrow(new UsernameNotFoundException("missing"));

        assertThatThrownBy(() -> service.login(new LoginRequestDTO("nobody", "Password1!")))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage("Invalid username or password");
    }

    @Test
    void loginRejectsAWrongPassword() {
        when(userDetailsService.loadUserByUsername("ana")).thenReturn(
                User.withUsername("ana").password("hash").authorities("ROLE_ASSOCIATE").build());
        when(encoder.matches("wrong", "hash")).thenReturn(false);

        assertThatThrownBy(() -> service.login(new LoginRequestDTO("ana", "wrong")))
                .isInstanceOf(BadCredentialsException.class);
        verify(repository, never()).findByUsernameIgnoreCase(any());
    }

    @Test
    void loginRejectsADeactivatedAccount() {
        when(userDetailsService.loadUserByUsername("ana")).thenReturn(
                User.withUsername("ana").password("hash").authorities("ROLE_ASSOCIATE").disabled(true).build());
        when(encoder.matches("Password1!", "hash")).thenReturn(true);

        assertThatThrownBy(() -> service.login(new LoginRequestDTO("ana", "Password1!")))
                .isInstanceOf(DisabledException.class)
                .hasMessageContaining("deactivated");
    }

    @Test
    void currentReturnsTheOfficer() {
        when(repository.findByUsernameIgnoreCase("ana"))
                .thenReturn(Optional.of(officer(7L, "ana", Role.ASSOCIATE, true)));

        OfficerDTO dto = service.current("ana");

        assertThat(dto.id()).isEqualTo(7L);
        assertThat(dto.username()).isEqualTo("ana");
    }

    @Test
    void currentRejectsADeletedOfficer() {
        when(repository.findByUsernameIgnoreCase("ghost")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.current("ghost"))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
