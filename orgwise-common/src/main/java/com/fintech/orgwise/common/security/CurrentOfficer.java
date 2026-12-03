package com.fintech.orgwise.common.security;

import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/** Static access to the authenticated {@link JwtPrincipal}. */
public final class CurrentOfficer {

    /**
     * Prevents instantiation of this static helper.
     *
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> Never called.</p>
     */
    private CurrentOfficer() {
    }

    /**
     * <p><b>Precondition:</b> Called on a thread serving a request that JwtFilter
     * authenticated.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @return the caller of the current request
     * @throws AuthenticationCredentialsNotFoundException if nobody is authenticated
     */
    public static JwtPrincipal get() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof JwtPrincipal principal) {
            return principal;
        }
        throw new AuthenticationCredentialsNotFoundException("No authenticated officer");
    }
}
