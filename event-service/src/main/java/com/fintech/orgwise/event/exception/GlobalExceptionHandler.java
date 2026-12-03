package com.fintech.orgwise.event.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Converts domain, validation and downstream failures into consistent JSON errors.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * Maps a missing event to 404.
     *
     * <p><b>Precondition:</b> e and r are non-null.</p>
     * <p><b>Postcondition:</b> The caller receives a 404 error body.</p>
     *
     * @param e the not-found exception
     * @param r current request
     * @return the 404 error body
     */
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<Map<String, Object>> missing(
            RuntimeException e, HttpServletRequest r) {
        return error(HttpStatus.NOT_FOUND, e.getMessage(), r, null);
    }

    /**
     * Maps a broken event rule to 409.
     *
     * <p><b>Precondition:</b> e and r are non-null.</p>
     * <p><b>Postcondition:</b> The caller receives a 409 error body.</p>
     *
     * @param e the business-rule exception
     * @param r current request
     * @return the 409 error body
     */
    @ExceptionHandler(BusinessRuleException.class)
    public ResponseEntity<Map<String, Object>> conflict(
            RuntimeException e, HttpServletRequest r) {
        return error(HttpStatus.CONFLICT, e.getMessage(), r, null);
    }

    /**
     * Maps a fail-closed dependency outage to 503.
     *
     * <p><b>Precondition:</b> e and r are non-null; the event was not changed.</p>
     * <p><b>Postcondition:</b> The caller receives a 503 error body.</p>
     *
     * @param e the unavailability exception
     * @param r current request
     * @return the 503 error body
     */
    @ExceptionHandler(ServiceUnavailableException.class)
    public ResponseEntity<Map<String, Object>> unavailable(
            RuntimeException e, HttpServletRequest r) {
        return error(HttpStatus.SERVICE_UNAVAILABLE, e.getMessage(), r, null);
    }

    /**
     * Maps a Feign error from expense-service: a 4xx keeps its status and message, anything else
     * becomes 503.
     *
     * <p><b>Precondition:</b> e and r are non-null.</p>
     * <p><b>Postcondition:</b> The caller receives either the downstream 4xx or a 503; the event
     * was not changed.</p>
     *
     * @param e the Feign exception
     * @param r current request
     * @return the matching error body
     */
    @ExceptionHandler(feign.FeignException.class)
    public ResponseEntity<Map<String, Object>> downstream(
            feign.FeignException e, HttpServletRequest r) {

        int code = e.status();
        HttpStatus s = HttpStatus.resolve(code);

        if (s == null || !s.is4xxClientError()) {
            return error(
                HttpStatus.SERVICE_UNAVAILABLE,
                "Expense service is unavailable; the event was not changed.",
                r,
                null
            );
        }

        String message = "Expense service rejected the requested operation.";

        java.util.regex.Matcher match = java.util.regex.Pattern
            .compile("\\\"message\\\"\\s*:\\s*\\\"([^\\\"]*)\\\"")
            .matcher(e.contentUTF8());

        if (match.find()) {
            message = match.group(1);
        }

        return error(s, message, r, null);
    }

    /**
     * Maps a bean-validation failure to 400 with one entry per invalid field.
     *
     * <p><b>Precondition:</b> e and r are non-null.</p>
     * <p><b>Postcondition:</b> The caller receives a 400 error body.</p>
     *
     * @param e the validation exception
     * @param r current request
     * @return the 400 error body with field details
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> invalid(
            MethodArgumentNotValidException e, HttpServletRequest r) {

        Map<String, String> details = new LinkedHashMap<>();

        e.getBindingResult().getFieldErrors().forEach(
                x -> details.put(x.getField(), x.getDefaultMessage())
        );

        return error(
            HttpStatus.BAD_REQUEST,
            "Request validation failed.",
            r,
            details
        );
    }

    /**
     * Maps an invalid argument, such as a bad page size, to 400.
     *
     * <p><b>Precondition:</b> e and r are non-null.</p>
     * <p><b>Postcondition:</b> The caller receives a 400 error body.</p>
     *
     * @param e the argument exception
     * @param r current request
     * @return the 400 error body
     */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> bad(
            IllegalArgumentException e, HttpServletRequest r) {
        return error(HttpStatus.BAD_REQUEST, e.getMessage(), r, null);
    }

    /**
     * Maps any unexpected failure to 500 without exposing internal details.
     *
     * <p><b>Precondition:</b> e and r are non-null; no more specific handler matched.</p>
     * <p><b>Postcondition:</b> The caller receives a 500 error body.</p>
     *
     * @param e the unexpected exception
     * @param r current request
     * @return the 500 error body
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> other(
            Exception e, HttpServletRequest r) {
        return error(
            HttpStatus.INTERNAL_SERVER_ERROR,
            "Unexpected server error.",
            r,
            null
        );
    }

    /**
     * Builds the standard JSON error body.
     *
     * <p><b>Precondition:</b> s, m and r are non-null.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @param s HTTP status
     * @param m message for the caller
     * @param r current request
     * @param d optional field details, may be null
     * @return the response with the error body
     */
    private ResponseEntity<Map<String, Object>> error(
            HttpStatus s,
            String m,
            HttpServletRequest r,
            Map<String, String> d) {

        Map<String, Object> b = new LinkedHashMap<>();

        b.put("timestamp", Instant.now());
        b.put("status", s.value());
        b.put("error", s.getReasonPhrase());
        b.put("message", m);
        b.put("path", r.getRequestURI());

        if (d != null) {
            b.put("details", d);
        }

        return ResponseEntity.status(s).body(b);
    }
}