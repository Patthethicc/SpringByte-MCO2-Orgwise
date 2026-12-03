package com.fintech.orgwise.event.client;

import feign.RequestInterceptor;
import feign.RequestTemplate;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetails;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/** Forwards the inbound bearer token over trusted service-to-service calls. */
@Component
public class FeignAuthForwardingInterceptor implements RequestInterceptor {

    /**
     * Copies the caller's Authorization header onto an outgoing Feign request so expense-service
     * sees the same identity.
     *
     * <p><b>Precondition:</b> template is non-null; the call runs on the thread serving the inbound
     * request.</p>
     * <p><b>Postcondition:</b> The request carries the caller's Authorization header when the
     * inbound request had one; otherwise it is unchanged.</p>
     *
     * @param template the outgoing request being built
     */
    @Override
    public void apply(RequestTemplate template) {
        RequestAttributes attrs = RequestContextHolder.getRequestAttributes();
        if (attrs instanceof ServletRequestAttributes s) {
            HttpServletRequest request = s.getRequest();
            String header = request.getHeader("Authorization");
            if (header != null && !header.isBlank()) {
                template.header("Authorization", header);
            }
        }
    }
}