package com.fintech.orgwise.identity.exception;

import com.fintech.orgwise.common.exception.GlobalExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Identity's advice bean. All mappings are inherited from the shared base; this subclass exists
 * so identity-specific exceptions can be added later without touching {@code orgwise-common}.
 */
@RestControllerAdvice
public class IdentityExceptionHandler extends GlobalExceptionHandler {
}
