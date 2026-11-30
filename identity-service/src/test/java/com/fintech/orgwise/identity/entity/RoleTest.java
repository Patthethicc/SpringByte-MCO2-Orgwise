package com.fintech.orgwise.identity.entity;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RoleTest {

    @Test
    void parsesExactNames() {
        assertThat(Role.from("ADMIN")).isEqualTo(Role.ADMIN);
        assertThat(Role.from("FINANCE_HEAD")).isEqualTo(Role.FINANCE_HEAD);
    }

    @Test
    void parsesCaseInsensitivelyAndStripsThePrefix() {
        assertThat(Role.from(" associate ")).isEqualTo(Role.ASSOCIATE);
        assertThat(Role.from("ROLE_OPERATIONS_HEAD")).isEqualTo(Role.OPERATIONS_HEAD);
    }

    @Test
    void rejectsBlankAndUnknownNames() {
        assertThatThrownBy(() -> Role.from(" "))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("required");
        assertThatThrownBy(() -> Role.from("TREASURER"))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("Unknown role");
    }
}
