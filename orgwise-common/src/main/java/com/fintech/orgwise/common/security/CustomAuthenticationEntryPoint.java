package com.fintech.orgwise.common.security;

import com.fintech.orgwise.common.exception.ErrorResponseDTO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.time.Instant;

/** Answers unauthenticated requests with a JSON 401 (MCO1's {@code CustomAuthenticationEntryPoint}). */
@Component
public class CustomAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private final ObjectMapper objectMapper;

    /**
     * @param objectMapper JSON writer
     */
    public CustomAuthenticationEntryPoint(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response, AuthenticationException ex)
            throws IOException {
        write(objectMapper, response, request, HttpStatus.UNAUTHORIZED,
                "Authentication required: provide a valid Bearer token");
    }

    /**
     * Writes a JSON {@link ErrorResponseDTO}. Shared with {@link CustomAccessDeniedHandler}.
     *
     * @param mapper   JSON writer
     * @param response servlet response
     * @param request  current request
     * @param status   HTTP status to send
     * @param message  message for the caller
     * @throws IOException if the response cannot be written
     */
    public static void write(ObjectMapper mapper, HttpServletResponse response, HttpServletRequest request,
                             HttpStatus status, String message) throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        ErrorResponseDTO body = new ErrorResponseDTO(Instant.now(), status.value(), status.getReasonPhrase(),
                message, request.getRequestURI(), null);
        response.getWriter().write(mapper.writeValueAsString(body));
    }
}
