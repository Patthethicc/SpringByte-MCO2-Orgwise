package com.fintech.orgwise.identity.config;

import com.fintech.orgwise.identity.entity.Officer;
import com.fintech.orgwise.identity.entity.Role;
import com.fintech.orgwise.identity.repository.OfficerRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class IdentityBootstrapConfigurationTest {

    private final OfficerRepository repository = mock(OfficerRepository.class);
    private final PasswordEncoder encoder = mock(PasswordEncoder.class);

    private static BootstrapProperties properties() {
        BootstrapProperties properties = new BootstrapProperties();
        properties.setUsername("admin");
        properties.setPassword("Admin@12345");
        properties.setFullName("System Administrator");
        properties.setEmail("admin@orgwise.local");
        return properties;
    }

    @Test
    void skipsWhenDisabled() {
        BootstrapProperties properties = properties();
        properties.setEnabled(false);

        assertThat(IdentityBootstrapConfiguration.bootstrap(repository, encoder, properties)).isFalse();
        verify(repository, never()).save(any());
    }

    @Test
    void skipsWhenAnActiveAdminAlreadyExists() {
        when(repository.countByRoleAndActiveTrue(Role.ADMIN)).thenReturn(1L);

        assertThat(IdentityBootstrapConfiguration.bootstrap(repository, encoder, properties())).isFalse();
        verify(repository, never()).save(any());
    }

    @Test
    void leavesAnExistingUsernameUntouched() {
        when(repository.countByRoleAndActiveTrue(Role.ADMIN)).thenReturn(0L);
        when(repository.existsByUsernameIgnoreCase("admin")).thenReturn(true);

        assertThat(IdentityBootstrapConfiguration.bootstrap(repository, encoder, properties())).isFalse();
        verify(repository, never()).save(any());
    }

    @Test
    void skipsABlankPassword() {
        BootstrapProperties properties = properties();
        properties.setPassword(" ");
        when(repository.countByRoleAndActiveTrue(Role.ADMIN)).thenReturn(0L);

        assertThat(IdentityBootstrapConfiguration.bootstrap(repository, encoder, properties)).isFalse();
        verify(repository, never()).save(any());
    }

    @Test
    void createsTheFirstAdmin() {
        when(repository.countByRoleAndActiveTrue(Role.ADMIN)).thenReturn(0L);
        when(repository.existsByUsernameIgnoreCase("admin")).thenReturn(false);
        when(encoder.encode("Admin@12345")).thenReturn("bcrypt");

        assertThat(IdentityBootstrapConfiguration.bootstrap(repository, encoder, properties())).isTrue();
        verify(repository).save(any(Officer.class));
    }

    @Test
    void defaultPropertiesAreUsable() {
        BootstrapProperties properties = new BootstrapProperties();

        assertThat(properties.isEnabled()).isTrue();
        assertThat(properties.getUsername()).isEqualTo("admin");
        assertThat(properties.getEmail()).contains("@");
        assertThat(Optional.ofNullable(properties.getFullName())).isPresent();

        properties.setEnabled(false);
        properties.setUsername("root");
        properties.setPassword("secret");
        properties.setFullName("Root");
        properties.setEmail("root@example.com");
        assertThat(properties.isEnabled()).isFalse();
        assertThat(properties.getUsername()).isEqualTo("root");
        assertThat(properties.getPassword()).isEqualTo("secret");
        assertThat(properties.getFullName()).isEqualTo("Root");
        assertThat(properties.getEmail()).isEqualTo("root@example.com");
    }
}
