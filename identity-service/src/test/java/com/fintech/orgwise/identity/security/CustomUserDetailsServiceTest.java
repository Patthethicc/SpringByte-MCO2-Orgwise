package com.fintech.orgwise.identity.security;

import com.fintech.orgwise.identity.entity.Officer;
import com.fintech.orgwise.identity.entity.Role;
import com.fintech.orgwise.identity.repository.OfficerRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CustomUserDetailsServiceTest {

    private final OfficerRepository repository = mock(OfficerRepository.class);
    private final CustomUserDetailsService service = new CustomUserDetailsService(repository);

    @Test
    void loadsAnActiveOfficerWithTheRoleAuthority() {
        Officer officer = new Officer("ana", "hash", "Ana", "ana@example.com", Role.FINANCE_HEAD);
        when(repository.findByUsernameIgnoreCase("ana")).thenReturn(Optional.of(officer));

        UserDetails details = service.loadUserByUsername("ana");

        assertThat(details.getUsername()).isEqualTo("ana");
        assertThat(details.getPassword()).isEqualTo("hash");
        assertThat(details.isEnabled()).isTrue();
        assertThat(details.getAuthorities()).extracting("authority").containsExactly("ROLE_FINANCE_HEAD");
    }

    @Test
    void reportsADeactivatedOfficerAsDisabled() {
        Officer officer = new Officer("ana", "hash", "Ana", "ana@example.com", Role.ASSOCIATE);
        officer.deactivate();
        when(repository.findByUsernameIgnoreCase("ana")).thenReturn(Optional.of(officer));

        assertThat(service.loadUserByUsername("ana").isEnabled()).isFalse();
    }

    @Test
    void rejectsAnUnknownUsername() {
        when(repository.findByUsernameIgnoreCase("nobody")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.loadUserByUsername("nobody"))
                .isInstanceOf(UsernameNotFoundException.class)
                .hasMessageContaining("nobody");
    }
}
