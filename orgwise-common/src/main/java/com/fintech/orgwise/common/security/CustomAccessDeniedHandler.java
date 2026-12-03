package com.fintech.orgwise.common.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;

/** Answers authenticated-but-forbidden requests with a JSON 403 (MCO1's {@code CustomAccessDeniedHandler}). */
@Component
public class CustomAccessDeniedHandler implements AccessDeniedHandler {

    private final ObjectMapper objectMapper;

    /**
     * <p><b>Precondition:</b> objectMapper is non-null.</p>
     * <p><b>Postcondition:</b> The handler is ready to write JSON 403 responses.</p>
     *
     * @param objectMapper JSON writer
     */
    public CustomAccessDeniedHandler(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    /**
     * Answers an authenticated request that lacks the required role with a JSON 403 body.
     *
     * <p><b>Precondition:</b> The response has not been committed.</p>
     * <p><b>Postcondition:</b> The response is committed with status 403 and an ErrorResponseDTO
     * body.</p>
     *
     * @param request the rejected request
     * @param response the response to write
     * @param ex the authorization failure
     * @throws IOException if the response body cannot be written
     */
    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response, AccessDeniedException ex)
            throws IOException {
        CustomAuthenticationEntryPoint.write(objectMapper, response, request, HttpStatus.FORBIDDEN,
                "You do not have permission to perform this action");
    }
}
