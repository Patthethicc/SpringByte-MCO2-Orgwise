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

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<Map<String, Object>> missing(
            RuntimeException e, HttpServletRequest r) {
        return error(HttpStatus.NOT_FOUND, e.getMessage(), r, null);
    }

    @ExceptionHandler(BusinessRuleException.class)
    public ResponseEntity<Map<String, Object>> conflict(
            RuntimeException e, HttpServletRequest r) {
        return error(HttpStatus.CONFLICT, e.getMessage(), r, null);
    }

    @ExceptionHandler(ServiceUnavailableException.class)
    public ResponseEntity<Map<String, Object>> unavailable(
            RuntimeException e, HttpServletRequest r) {
        return error(HttpStatus.SERVICE_UNAVAILABLE, e.getMessage(), r, null);
    }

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

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> bad(
            IllegalArgumentException e, HttpServletRequest r) {
        return error(HttpStatus.BAD_REQUEST, e.getMessage(), r, null);
    }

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