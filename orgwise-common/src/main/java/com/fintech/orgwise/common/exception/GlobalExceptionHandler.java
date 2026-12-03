package com.fintech.orgwise.common.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Base exception-to-HTTP mapping shared by every service.
 *
 * <p>This class is deliberately not annotated with {@code @RestControllerAdvice}: each service
 * extends it and annotates the subclass, so it can add service-specific handlers without two
 * advice beans fighting over the same exceptions.</p>
 */
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /**
     * <p><b>Precondition:</b> ex and request are non-null.</p>
     * <p><b>Postcondition:</b> The caller receives a 404 error body with the exception message.</p>
     *
     * @param ex      missing resource
     * @param request current request
     * @return 404
     */
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorResponseDTO> handleNotFound(ResourceNotFoundException ex,
                                                           HttpServletRequest request) {
        return build(HttpStatus.NOT_FOUND, ex.getMessage(), request, null);
    }

    /**
     * <p><b>Precondition:</b> ex and request are non-null.</p>
     * <p><b>Postcondition:</b> The caller receives a 409 error body with the broken rule.</p>
     *
     * @param ex      broken business rule
     * @param request current request
     * @return 409
     */
    @ExceptionHandler(BusinessRuleException.class)
    public ResponseEntity<ErrorResponseDTO> handleBusinessRule(BusinessRuleException ex,
                                                               HttpServletRequest request) {
        return build(HttpStatus.CONFLICT, ex.getMessage(), request, null);
    }

    /**
     * <p><b>Precondition:</b> ex and request are non-null; the operation failed closed and changed
     * nothing.</p>
     * <p><b>Postcondition:</b> The caller receives a 503 error body explaining what is
     * unavailable.</p>
     *
     * @param ex      dependency outage after the request failed closed
     * @param request current request
     * @return 503
     */
    @ExceptionHandler(ServiceUnavailableException.class)
    public ResponseEntity<ErrorResponseDTO> handleUnavailable(ServiceUnavailableException ex,
                                                              HttpServletRequest request) {
        return build(HttpStatus.SERVICE_UNAVAILABLE, ex.getMessage(), request, null);
    }

    /**
     * Handles a unique-constraint race that slipped past the service-layer pre-check.
     *
     * <p><b>Precondition:</b> ex and request are non-null.</p>
     * <p><b>Postcondition:</b> The violation is logged at WARN and the caller receives a generic
     * 409 with no SQL details.</p>
     *
     * @param ex      database integrity failure
     * @param request current request
     * @return 409 without leaking SQL details
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponseDTO> handleIntegrity(DataIntegrityViolationException ex,
                                                            HttpServletRequest request) {
        log.warn("Integrity violation on {}: {}", request.getRequestURI(), ex.getMostSpecificCause().getMessage());
        return build(HttpStatus.CONFLICT, "The request conflicts with existing data", request, null);
    }

    /**
     * <p><b>Precondition:</b> ex and request are non-null.</p>
     * <p><b>Postcondition:</b> The caller receives a 400 whose details map holds the first message
     * for each invalid field.</p>
     *
     * @param ex      bean-validation failure
     * @param request current request
     * @return 400 with one entry per invalid field
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponseDTO> handleValidation(MethodArgumentNotValidException ex,
                                                             HttpServletRequest request) {
        Map<String, String> fields = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(error -> fields.putIfAbsent(error.getField(), error.getDefaultMessage()));
        return build(HttpStatus.BAD_REQUEST, "Validation failed", request, fields);
    }

    /**
     * <p><b>Precondition:</b> ex is one of the mapped bad-input exceptions; request is
     * non-null.</p>
     * <p><b>Postcondition:</b> The caller receives a 400 with a message naming the malformed body
     * or parameter.</p>
     *
     * @param ex      unreadable body, bad parameter type or bad argument
     * @param request current request
     * @return 400
     */
    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class,
            IllegalArgumentException.class})
    public ResponseEntity<ErrorResponseDTO> handleBadRequest(Exception ex, HttpServletRequest request) {
        String message = ex instanceof HttpMessageNotReadableException
                ? "Malformed JSON request body"
                : ex instanceof MethodArgumentTypeMismatchException mismatch
                ? "Invalid value for parameter '" + mismatch.getName() + "'"
                : ex.getMessage();
        return build(HttpStatus.BAD_REQUEST, message, request, null);
    }

    /**
     * <p><b>Precondition:</b> ex and request are non-null.</p>
     * <p><b>Postcondition:</b> The caller receives a 404 with a generic message.</p>
     *
     * @param ex      unknown URL
     * @param request current request
     * @return 404
     */
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorResponseDTO> handleNoResource(NoResourceFoundException ex,
                                                             HttpServletRequest request) {
        return build(HttpStatus.NOT_FOUND, "Resource not found", request, null);
    }

    /**
     * <p><b>Precondition:</b> ex and request are non-null; the caller is authenticated.</p>
     * <p><b>Postcondition:</b> The caller receives a 403 error body.</p>
     *
     * @param ex      authorisation failure from {@code @PreAuthorize} or the service layer
     * @param request current request
     * @return 403
     */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponseDTO> handleAccessDenied(AccessDeniedException ex,
                                                               HttpServletRequest request) {
        return build(HttpStatus.FORBIDDEN, ex.getMessage(), request, null);
    }

    /**
     * Covers bad credentials, disabled accounts and a missing principal.
     *
     * <p><b>Precondition:</b> ex and request are non-null.</p>
     * <p><b>Postcondition:</b> The caller receives a 401 error body.</p>
     *
     * @param ex      authentication failure
     * @param request current request
     * @return 401
     */
    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ErrorResponseDTO> handleUnauthenticated(AuthenticationException ex,
                                                                  HttpServletRequest request) {
        return build(HttpStatus.UNAUTHORIZED, ex.getMessage(), request, null);
    }

    /**
     * <p><b>Precondition:</b> ex and request are non-null; no more specific handler matched.</p>
     * <p><b>Postcondition:</b> The stack trace is logged at ERROR and the caller receives a 500
     * with no internal details.</p>
     *
     * @param ex      anything unexpected
     * @param request current request
     * @return 500 without internal details
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponseDTO> handleUnexpected(Exception ex, HttpServletRequest request) {
        log.error("Unexpected error on {}", request.getRequestURI(), ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred", request, null);
    }

    /**
     * Builds the standard error response.
     *
     * <p><b>Precondition:</b> status, message and request are non-null.</p>
     * <p><b>Postcondition:</b> Returns a response with the given status and a body stamped with the
     * current time and request path.</p>
     *
     * @param status  HTTP status
     * @param message message for the caller
     * @param request current request
     * @param details optional field errors
     * @return the response entity
     */
    protected static ResponseEntity<ErrorResponseDTO> build(HttpStatus status, String message,
                                                            HttpServletRequest request, Map<String, String> details) {
        return ResponseEntity.status(status).body(new ErrorResponseDTO(Instant.now(), status.value(),
                status.getReasonPhrase(), message, request.getRequestURI(), details));
    }
}
