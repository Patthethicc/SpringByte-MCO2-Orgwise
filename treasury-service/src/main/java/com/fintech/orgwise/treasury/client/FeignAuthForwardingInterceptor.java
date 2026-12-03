package com.fintech.orgwise.treasury.client;

import com.fintech.orgwise.treasury.security.JwtTokenService;
import feign.RequestInterceptor;
import feign.RequestTemplate;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * Adds an {@code Authorization} header to every outgoing Feign request.
 *
 * <p>If the call happens while serving an HTTP request, the caller's own bearer token is
 * forwarded so expense-service applies the same identity (RFC-001 section 6). Background work
 * with no request (the reconciler) gets a short-lived service token instead. This mirrors
 * {@code orgwise-common}'s {@code FeignAuthInterceptor}.</p>
 *
 * <p>Circuit breakers run on the calling thread
 * ({@code spring.cloud.circuitbreaker.resilience4j.disable-thread-pool=true}), so the request
 * context is visible here.</p>
 */
@Component
public class FeignAuthForwardingInterceptor implements RequestInterceptor {

    private final JwtTokenService tokenService;

    /**
     * <p><b>Precondition:</b> tokenService is non-null.</p>
     * <p><b>Postcondition:</b> The interceptor is ready to add Authorization headers.</p>
     *
     * @param tokenService used to mint service tokens when no user token is available
     */
    public FeignAuthForwardingInterceptor(JwtTokenService tokenService) {
        this.tokenService = tokenService;
    }

    /**
     * Adds the Authorization header to an outgoing Feign request, forwarding the caller's bearer
     * token or, for background work, minting a service token.
     *
     * <p><b>Precondition:</b> template is non-null; for forwarding, the call runs on the request
     * thread.</p>
     * <p><b>Postcondition:</b> The request carries exactly one Authorization header; an existing
     * header is left unchanged.</p>
     *
     * @param template the outgoing request being built
     */
    @Override
    public void apply(RequestTemplate template) {
        if (template.headers().containsKey(HttpHeaders.AUTHORIZATION)) {
            return;
        }
        String incoming = currentAuthorizationHeader();
        if (incoming != null && incoming.startsWith("Bearer ")) {
            template.header(HttpHeaders.AUTHORIZATION, incoming);
        } else {
            template.header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenService.generateServiceToken());
        }
    }

    /**
     * Reads the Authorization header of the HTTP request being served on this thread, if any.
     *
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @return the raw header value, or null outside a servlet request or when the header is absent
     */
    private static String currentAuthorizationHeader() {
        RequestAttributes attributes = RequestContextHolder.getRequestAttributes();
        if (attributes instanceof ServletRequestAttributes servlet) {
            HttpServletRequest request = servlet.getRequest();
            return request.getHeader(HttpHeaders.AUTHORIZATION);
        }
        return null;
    }
}
