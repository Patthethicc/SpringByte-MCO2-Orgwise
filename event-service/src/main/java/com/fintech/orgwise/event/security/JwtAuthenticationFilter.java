package com.fintech.orgwise.event.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Validates bearer JWTs and installs the role authority.
 */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtTokenService tokens;

    /**
     * Creates the filter.
     *
     * <p><b>Precondition:</b> tokens is non-null.</p>
     * <p><b>Postcondition:</b> The filter is ready to authenticate requests.</p>
     *
     * @param tokens JWT verifier
     */
    public JwtAuthenticationFilter(JwtTokenService tokens) {
        this.tokens = tokens;
    }

    /**
     * Authenticates the request from its bearer token, then passes it down the filter chain.
     *
     * <p><b>Precondition:</b> All arguments are non-null.</p>
     * <p><b>Postcondition:</b> A valid token leaves a JwtPrincipal with its role authority in the
     * security context; an invalid token leaves the context empty; the chain always continues.</p>
     *
     * @param req current request
     * @param res current response
     * @param chain remaining filters
     * @throws ServletException if a later filter fails
     * @throws IOException if a later filter fails while writing
     */
    @Override
    protected void doFilterInternal(
        HttpServletRequest req,
        HttpServletResponse res,
        FilterChain chain
    ) throws ServletException, IOException {
        String header = req.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            try {
                JwtPrincipal principal = tokens.parse(header.substring(7));
                var auth = new UsernamePasswordAuthenticationToken(
                    principal,
                    null,
                    List.of(new SimpleGrantedAuthority("ROLE_" + principal.role()))
                );
                SecurityContextHolder.getContext().setAuthentication(auth);
            } catch (Exception ignored) {
                SecurityContextHolder.clearContext();
            }
        }
        chain.doFilter(req, res);
    }
}