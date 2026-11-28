package com.fintech.orgwise.identity.support;

import com.fintech.orgwise.common.security.CustomAccessDeniedHandler;
import com.fintech.orgwise.common.security.CustomAuthenticationEntryPoint;
import com.fintech.orgwise.common.security.JwtFilter;
import com.fintech.orgwise.common.security.JwtUtil;
import com.fintech.orgwise.identity.config.SecurityConfig;
import com.fintech.orgwise.identity.exception.IdentityExceptionHandler;
import org.springframework.context.annotation.Import;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Imports the real security chain, shared JWT plumbing and error handling into slices. */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Import({SecurityConfig.class, JwtFilter.class, JwtUtil.class, CustomAuthenticationEntryPoint.class,
        CustomAccessDeniedHandler.class, IdentityExceptionHandler.class})
public @interface WebSliceTest {
}
