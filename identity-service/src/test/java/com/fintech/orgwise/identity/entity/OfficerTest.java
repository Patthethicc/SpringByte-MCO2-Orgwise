package com.fintech.orgwise.identity.entity;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OfficerTest {

    @Test
    void createsAnActiveOfficerAndTrimsText() {
        Officer officer = new Officer("  ana ", "hash", " Ana Reyes ", " ANA@example.com ", Role.ASSOCIATE);

        assertThat(officer.getUsername()).isEqualTo("ana");
        assertThat(officer.getFullName()).isEqualTo("Ana Reyes");
        assertThat(officer.getEmail()).isEqualTo("ANA@example.com");
        assertThat(officer.getRole()).isEqualTo(Role.ASSOCIATE);
        assertThat(officer.isActive()).isTrue();
        assertThat(officer.getCreatedAt()).isNotNull();
        assertThat(officer.getUpdatedAt()).isNotNull();
    }

    @Test
    void rejectsMissingFields() {
        assertThatThrownBy(() -> new Officer(" ", "hash", "Ana", "a@b.c", Role.ASSOCIATE))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("Username");
        assertThatThrownBy(() -> new Officer("ana", null, "Ana", "a@b.c", Role.ASSOCIATE))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("Password hash");
        assertThatThrownBy(() -> new Officer("ana", "hash", " ", "a@b.c", Role.ASSOCIATE))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("Full name");
        assertThatThrownBy(() -> new Officer("ana", "hash", "Ana", " ", Role.ASSOCIATE))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("Email");
        assertThatThrownBy(() -> new Officer("ana", "hash", "Ana", "a@b.c", null))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("Role");
    }

    @Test
    void changesRoleAndRejectsNull() {
        Officer officer = new Officer("ana", "hash", "Ana", "a@b.c", Role.ASSOCIATE);

        officer.changeRole(Role.FINANCE_HEAD);

        assertThat(officer.getRole()).isEqualTo(Role.FINANCE_HEAD);
        assertThatThrownBy(() -> officer.changeRole(null)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void togglesActivation() {
        Officer officer = new Officer("ana", "hash", "Ana", "a@b.c", Role.ASSOCIATE);

        officer.deactivate();
        assertThat(officer.isActive()).isFalse();

        officer.activate();
        assertThat(officer.isActive()).isTrue();
    }

    @Test
    void touchSetsTimestamps() {
        Officer officer = new Officer("ana", "hash", "Ana", "a@b.c", Role.ASSOCIATE);

        officer.touch();

        assertThat(officer.getUpdatedAt()).isNotNull();
    }

    @Test
    void equalityUsesTheDatabaseId() {
        Officer first = new Officer("ana", "hash", "Ana", "a@b.c", Role.ASSOCIATE);
        Officer second = new Officer("ana", "hash", "Ana", "a@b.c", Role.ASSOCIATE);

        assertThat(first).isEqualTo(first).isNotEqualTo(second).hasSameHashCodeAs(second);
        assertThat(first).isNotEqualTo("ana");
    }
}
