package com.fintech.orgwise.common.security;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtPrincipalTest {

    private final JwtPrincipal principal = new JwtPrincipal(7L, "ana", "ASSOCIATE");

    @Test
    void matchesARoleCaseInsensitively() {
        assertThat(principal.hasAnyRole("associate")).isTrue();
        assertThat(principal.hasAnyRole("FINANCE_HEAD", "ASSOCIATE")).isTrue();
    }

    @Test
    void acceptsTheRolePrefix() {
        assertThat(principal.hasAnyRole("ROLE_ASSOCIATE")).isTrue();
    }

    @Test
    void rejectsOtherRolesAndNulls() {
        assertThat(principal.hasAnyRole("ADMIN")).isFalse();
        assertThat(principal.hasAnyRole((String[]) null)).isFalse();
        assertThat(principal.hasAnyRole((String) null)).isFalse();
        assertThat(new JwtPrincipal(1L, "x", null).hasAnyRole("ADMIN")).isFalse();
    }

    @Test
    void toStringIsTheUsername() {
        assertThat(principal).hasToString("ana");
    }

    @Test
    void currentOfficerReturnsThePrincipalAndRejectsAnonymous() {
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(new MockHttpServletRequest()));
        SecurityContextHolder.getContext().setAuthentication(
                new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(principal, null));

        assertThat(CurrentOfficer.get()).isEqualTo(principal);

        SecurityContextHolder.clearContext();
        assertThatThrownBy(CurrentOfficer::get)
                .isInstanceOf(org.springframework.security.authentication.AuthenticationCredentialsNotFoundException.class);
    }

    @AfterEach
    void cleanup() {
        SecurityContextHolder.clearContext();
        RequestContextHolder.resetRequestAttributes();
    }
}
