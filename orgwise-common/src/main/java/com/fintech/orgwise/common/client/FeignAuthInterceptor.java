package com.fintech.orgwise.common.client;

import com.fintech.orgwise.common.security.JwtUtil;
import feign.RequestInterceptor;
import feign.RequestTemplate;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * Adds an {@code Authorization} header to every outgoing Feign request.
 *
 * <p>If the call happens while serving an HTTP request, the caller's own bearer token is
 * forwarded, so the downstream service applies the same identity (RFC-001 section 6).
 * Background work with no request gets a short-lived service token instead.</p>
 *
 * <p>Circuit breakers must run on the calling thread
 * ({@code spring.cloud.circuitbreaker.resilience4j.disable-thread-pool=true}) for the request
 * context to be visible here.</p>
 */
@Component
@ConditionalOnClass(name = "feign.RequestInterceptor")
public class FeignAuthInterceptor implements RequestInterceptor {

    private final JwtUtil jwtUtil;
    private final String serviceName;

    /**
     * <p><b>Precondition:</b> jwtUtil is non-null; serviceName is the calling service's application
     * name.</p>
     * <p><b>Postcondition:</b> The interceptor is ready to add an Authorization header to Feign
     * requests.</p>
     *
     * @param jwtUtil     mints a service token when no user token is available
     * @param serviceName this service's name, used as the service-token subject
     */
    public FeignAuthInterceptor(JwtUtil jwtUtil,
                                @Value("${spring.application.name:orgwise-service}") String serviceName) {
        this.jwtUtil = jwtUtil;
        this.serviceName = serviceName;
    }

    /**
     * Adds the Authorization header to an outgoing Feign request, forwarding the caller's bearer
     * token when there is one and otherwise minting a short-lived service token.
     *
     * <p><b>Precondition:</b> template is non-null; for forwarding, the circuit breaker runs on the
     * request thread.</p>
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
            template.header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtUtil.generateServiceToken(serviceName));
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
