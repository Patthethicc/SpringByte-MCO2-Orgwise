package com.fintech.orgwise.identity.repository;

import com.fintech.orgwise.identity.entity.Officer;
import com.fintech.orgwise.identity.entity.Role;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class OfficerRepositoryTest {

    @Autowired
    private OfficerRepository repository;

    @Test
    void findsUsernamesCaseInsensitively() {
        repository.save(new Officer("ana.reyes", "hash", "Ana Reyes", "ana@example.com", Role.ASSOCIATE));

        assertThat(repository.findByUsernameIgnoreCase("ANA.REYES")).isPresent();
        assertThat(repository.findByUsernameIgnoreCase("missing")).isEmpty();
    }

    @Test
    void detectsTakenUsernamesAndEmails() {
        repository.save(new Officer("ana", "hash", "Ana", "ana@example.com", Role.ASSOCIATE));

        assertThat(repository.existsByUsernameIgnoreCase("ANA")).isTrue();
        assertThat(repository.existsByEmailIgnoreCase("ANA@EXAMPLE.COM")).isTrue();
        assertThat(repository.existsByUsernameIgnoreCase("other")).isFalse();
        assertThat(repository.existsByEmailIgnoreCase("other@example.com")).isFalse();
    }

    @Test
    void countsOnlyActiveOfficersWithARole() {
        Officer active = new Officer("admin", "hash", "Admin", "admin@example.com", Role.ADMIN);
        Officer inactive = new Officer("old", "hash", "Old", "old@example.com", Role.ADMIN);
        inactive.deactivate();
        repository.save(active);
        repository.save(inactive);

        assertThat(repository.countByRoleAndActiveTrue(Role.ADMIN)).isEqualTo(1);
        assertThat(repository.countByRoleAndActiveTrue(Role.ASSOCIATE)).isZero();
    }

    @Test
    void savesAndFindsById() {
        Officer saved = repository.save(
                new Officer("ana", "hash", "Ana", "ana@example.com", Role.ASSOCIATE));

        assertThat(repository.findById(saved.getId())).contains(saved);
        assertThat(repository.count()).isEqualTo(1);
    }
}
