package com.fintech.orgwise.identity.service;

import com.fintech.orgwise.common.dto.PageResponseDTO;
import com.fintech.orgwise.common.exception.BusinessRuleException;
import com.fintech.orgwise.common.exception.ResourceNotFoundException;
import com.fintech.orgwise.identity.dto.CreateOfficerRequestDTO;
import com.fintech.orgwise.identity.dto.OfficerDTO;
import com.fintech.orgwise.identity.entity.Officer;
import com.fintech.orgwise.identity.entity.Role;
import com.fintech.orgwise.identity.repository.OfficerRepository;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OfficerServiceTest {

    private final OfficerRepository repository = mock(OfficerRepository.class);
    private final PasswordEncoder encoder = mock(PasswordEncoder.class);
    private final OfficerService service = new OfficerService(repository, encoder);

    private static Officer officer(long id, String username, Role role, boolean active) {
        Officer officer = new Officer(username, "hash", "Ana Reyes", username + "@example.com", role);
        ReflectionTestUtils.setField(officer, "id", id);
        if (!active) {
            officer.deactivate();
        }
        return officer;
    }

    @Test
    void getByIdReturnsTheOfficer() {
        when(repository.findById(7L)).thenReturn(Optional.of(officer(7L, "ana", Role.ASSOCIATE, true)));

        assertThat(service.getById(7L).username()).isEqualTo("ana");
    }

    @Test
    void getByIdRejectsAMissingOfficer() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getById(99L)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void getByUsernameIsCaseInsensitive() {
        when(repository.findByUsernameIgnoreCase("ANA"))
                .thenReturn(Optional.of(officer(7L, "ana", Role.ASSOCIATE, true)));

        assertThat(service.getByUsername("ANA").id()).isEqualTo(7L);
    }

    @Test
    void getByUsernameRejectsAMissingOfficer() {
        when(repository.findByUsernameIgnoreCase("ghost")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getByUsername("ghost"))
                .isInstanceOf(ResourceNotFoundException.class).hasMessageContaining("ghost");
    }

    @Test
    void meDelegatesToTheUsernameLookup() {
        when(repository.findByUsernameIgnoreCase("ana"))
                .thenReturn(Optional.of(officer(7L, "ana", Role.ASSOCIATE, true)));

        assertThat(service.me("ana").username()).isEqualTo("ana");
    }

    @Test
    void listAppliesSearchRoleAndActiveFilters() {
        Pageable pageable = PageRequest.of(0, 20);
        var page = new PageImpl<>(List.of(officer(7L, "ana", Role.FINANCE_HEAD, true)), pageable, 1);
        when(repository.findAll(any(Specification.class), eq(pageable))).thenReturn(page);

        PageResponseDTO<OfficerDTO> response = service.list("ana", Role.FINANCE_HEAD, true, pageable);

        assertThat(response.content()).hasSize(1);
        assertThat(response.content().get(0).username()).isEqualTo("ana");
        assertThat(response.totalElements()).isEqualTo(1);
    }

    @Test
    void listAllowsAllFiltersToBeNull() {
        Pageable pageable = PageRequest.of(0, 20);
        when(repository.findAll(any(Specification.class), eq(pageable)))
                .thenReturn(new PageImpl<>(List.of(), pageable, 0));

        assertThat(service.list(null, null, null, pageable).content()).isEmpty();
    }

    @Test
    void listIgnoresABlankSearch() {
        Pageable pageable = PageRequest.of(0, 20);
        when(repository.findAll(any(Specification.class), eq(pageable)))
                .thenReturn(new PageImpl<>(List.of(), pageable, 0));

        assertThat(service.list("  ", null, false, pageable).content()).isEmpty();
    }

    @Test
    void createNormalisesAndSaves() {
        when(repository.existsByUsernameIgnoreCase("ana")).thenReturn(false);
        when(repository.existsByEmailIgnoreCase("ana@example.com")).thenReturn(false);
        when(encoder.encode("Password1!")).thenReturn("bcrypt");
        when(repository.save(any(Officer.class))).thenAnswer(invocation -> {
            Officer saved = invocation.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 5L);
            return saved;
        });

        OfficerDTO created = service.create(new CreateOfficerRequestDTO(
                " Ana ", "Password1!", "Ana Reyes", " ANA@Example.com ", Role.OPERATIONS_HEAD));

        assertThat(created.username()).isEqualTo("ana");
        assertThat(created.role()).isEqualTo(Role.OPERATIONS_HEAD);
        assertThat(created.id()).isEqualTo(5L);
    }

    @Test
    void createRejectsATakenUsername() {
        when(repository.existsByUsernameIgnoreCase("ana")).thenReturn(true);

        assertThatThrownBy(() -> service.create(new CreateOfficerRequestDTO(
                "ana", "Password1!", "Ana", "ana@example.com", Role.ASSOCIATE)))
                .isInstanceOf(BusinessRuleException.class).hasMessageContaining("already taken");
        verify(repository, never()).save(any());
    }

    @Test
    void createRejectsATakenEmail() {
        when(repository.existsByUsernameIgnoreCase("ana")).thenReturn(false);
        when(repository.existsByEmailIgnoreCase("ana@example.com")).thenReturn(true);

        assertThatThrownBy(() -> service.create(new CreateOfficerRequestDTO(
                "ana", "Password1!", "Ana", "ana@example.com", Role.ASSOCIATE)))
                .isInstanceOf(BusinessRuleException.class).hasMessageContaining("already registered");
    }

    @Test
    void changeRoleReturnsUnchangedWhenTheRoleIsTheSame() {
        Officer target = officer(7L, "ana", Role.ASSOCIATE, true);
        when(repository.findById(7L)).thenReturn(Optional.of(target));

        assertThat(service.changeRole(7L, Role.ASSOCIATE, "admin").role()).isEqualTo(Role.ASSOCIATE);
        verify(repository, never()).save(any());
    }

    @Test
    void changeRoleRejectsSelfDemotion() {
        Officer target = officer(1L, "admin", Role.ADMIN, true);
        when(repository.findById(1L)).thenReturn(Optional.of(target));

        assertThatThrownBy(() -> service.changeRole(1L, Role.ASSOCIATE, "admin"))
                .isInstanceOf(BusinessRuleException.class).hasMessageContaining("own admin");
    }

    @Test
    void changeRoleProtectsTheLastAdmin() {
        Officer target = officer(1L, "admin", Role.ADMIN, true);
        when(repository.findById(1L)).thenReturn(Optional.of(target));
        when(repository.countByRoleAndActiveTrue(Role.ADMIN)).thenReturn(1L);

        assertThatThrownBy(() -> service.changeRole(1L, Role.ASSOCIATE, "other-admin"))
                .isInstanceOf(BusinessRuleException.class).hasMessageContaining("At least one");
    }

    @Test
    void changeRoleUpdatesAndSaves() {
        Officer target = officer(7L, "ana", Role.ASSOCIATE, true);
        when(repository.findById(7L)).thenReturn(Optional.of(target));
        when(repository.save(target)).thenReturn(target);

        OfficerDTO updated = service.changeRole(7L, Role.FINANCE_HEAD, "admin");

        assertThat(updated.role()).isEqualTo(Role.FINANCE_HEAD);
        verify(repository).save(target);
    }

    @Test
    void setActiveReturnsUnchangedWhenTheStateMatches() {
        Officer target = officer(7L, "ana", Role.ASSOCIATE, true);
        when(repository.findById(7L)).thenReturn(Optional.of(target));

        assertThat(service.setActive(7L, true, "admin").active()).isTrue();
        verify(repository, never()).save(any());
    }

    @Test
    void setActiveRejectsSelfDeactivation() {
        Officer target = officer(1L, "admin", Role.ADMIN, true);
        when(repository.findById(1L)).thenReturn(Optional.of(target));

        assertThatThrownBy(() -> service.setActive(1L, false, "admin"))
                .isInstanceOf(BusinessRuleException.class).hasMessageContaining("own account");
    }

    @Test
    void setActiveProtectsTheLastAdmin() {
        Officer target = officer(1L, "admin", Role.ADMIN, true);
        when(repository.findById(1L)).thenReturn(Optional.of(target));
        when(repository.countByRoleAndActiveTrue(Role.ADMIN)).thenReturn(1L);

        assertThatThrownBy(() -> service.setActive(1L, false, "other-admin"))
                .isInstanceOf(BusinessRuleException.class).hasMessageContaining("At least one");
    }

    @Test
    void setActiveDeactivatesAndReactivates() {
        Officer target = officer(7L, "ana", Role.ASSOCIATE, true);
        when(repository.findById(7L)).thenReturn(Optional.of(target));
        when(repository.save(target)).thenReturn(target);

        assertThat(service.setActive(7L, false, "admin").active()).isFalse();
        assertThat(service.setActive(7L, true, "admin").active()).isTrue();
    }
}
