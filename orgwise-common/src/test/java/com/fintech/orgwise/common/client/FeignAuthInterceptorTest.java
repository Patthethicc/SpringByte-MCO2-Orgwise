package com.fintech.orgwise.common.client;

import com.fintech.orgwise.common.security.JwtUtil;
import feign.RequestTemplate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class FeignAuthInterceptorTest {

    private final JwtUtil jwtUtil = new JwtUtil(
            "dGVzdC1vbmx5LXNlY3JldC1mb3Itb3Jnd2lzZS1jb21tb24tdGVzdHMhIQ==",
            Duration.ofHours(8), Duration.ofMinutes(5));
    private final FeignAuthInterceptor interceptor = new FeignAuthInterceptor(jwtUtil, "expense-service");

    @AfterEach
    void resetContext() {
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void forwardsTheCallersBearerToken() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(HttpHeaders.AUTHORIZATION, "Bearer user-token");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
        RequestTemplate template = new RequestTemplate();

        interceptor.apply(template);

        assertThat(template.headers().get(HttpHeaders.AUTHORIZATION)).containsExactly("Bearer user-token");
    }

    @Test
    void mintsAServiceTokenWhenThereIsNoRequest() {
        RequestTemplate template = new RequestTemplate();

        interceptor.apply(template);

        String header = template.headers().get(HttpHeaders.AUTHORIZATION).iterator().next();
        assertThat(header).startsWith("Bearer ");
        JwtUtilTestAccess.parse(jwtUtil, header.substring("Bearer ".length()));
    }

    @Test
    void mintsAServiceTokenWhenTheIncomingHeaderIsNotBearer() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(HttpHeaders.AUTHORIZATION, "Basic abc");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
        RequestTemplate template = new RequestTemplate();

        interceptor.apply(template);

        String header = template.headers().get(HttpHeaders.AUTHORIZATION).iterator().next();
        assertThat(header).startsWith("Bearer ");
        assertThat(jwtUtil.parse(header.substring("Bearer ".length())).role()).isEqualTo("SERVICE");
    }

    @Test
    void doesNotOverwriteAnExplicitAuthorizationHeader() {
        RequestTemplate template = new RequestTemplate();
        template.header(HttpHeaders.AUTHORIZATION, "Bearer explicit");

        interceptor.apply(template);

        assertThat(template.headers().get(HttpHeaders.AUTHORIZATION)).containsExactly("Bearer explicit");
    }

    /** Small helper so the test asserts on the minted token without duplicating parsing code. */
    private static final class JwtUtilTestAccess {
        private static void parse(JwtUtil util, String token) {
            assertThat(util.parse(token).role()).isEqualTo("SERVICE");
            assertThat(util.parse(token).username()).isEqualTo("expense-service");
        }
    }
}
