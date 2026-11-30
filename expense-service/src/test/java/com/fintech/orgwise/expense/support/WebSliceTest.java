package com.fintech.orgwise.expense.support;

import com.fintech.orgwise.common.security.*;
import com.fintech.orgwise.expense.exception.GlobalExceptionHandler;
import com.fintech.orgwise.expense.security.SecurityConfig;
import org.springframework.context.annotation.Import;

import java.lang.annotation.*;

/** Imports the real security chain, shared JWT plumbing and error handling into web slices. */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Import({SecurityConfig.class, JwtFilter.class, JwtUtil.class, CustomAuthenticationEntryPoint.class,
        CustomAccessDeniedHandler.class, GlobalExceptionHandler.class})
public @interface WebSliceTest {
}
