package com.fintech.orgwise.expense.exception;

import com.fintech.orgwise.common.exception.ErrorResponseDTO;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.http.*;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.annotation.*;

/** The shared error mapping plus the two cases this service needs. */
@RestControllerAdvice
public class GlobalExceptionHandler extends com.fintech.orgwise.common.exception.GlobalExceptionHandler {

    /**
     * Maps a lock or optimistic-version conflict to 409 so the caller can retry.
     *
     * <p><b>Precondition:</b> ex and request are non-null.</p>
     * <p><b>Postcondition:</b> The caller receives a 409 error body; the losing transaction was
     * rolled back.</p>
     *
     * @param ex      lock or version failure
     * @param request current request
     * @return 409 when another request changed the row first
     */
    @ExceptionHandler(ConcurrencyFailureException.class)
    public ResponseEntity<ErrorResponseDTO> handleConcurrency(ConcurrencyFailureException ex,
                                                              HttpServletRequest request) {
        return build(HttpStatus.CONFLICT, "Another request changed this record; please retry", request, null);
    }

    /**
     * Keeps the framework's own status (for example 405) instead of turning it into a 500.
     *
     * <p><b>Precondition:</b> ex and request are non-null; no more specific handler matched.</p>
     * <p><b>Postcondition:</b> The caller receives the framework's own status when it has one,
     * otherwise a 500 with no internal details.</p>
     *
     * @param ex      unhandled exception
     * @param request current request
     * @return the framework status, or the shared safe 500
     */
    @Override
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponseDTO> handleUnexpected(Exception ex, HttpServletRequest request) {
        if (ex instanceof ErrorResponse known) {
            HttpStatus status = HttpStatus.valueOf(known.getStatusCode().value());
            return build(status, status.getReasonPhrase(), request, null);
        }
        return super.handleUnexpected(ex, request);
    }
}
