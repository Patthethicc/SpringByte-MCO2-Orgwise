package com.fintech.orgwise.reporting.exception;

import com.fintech.orgwise.common.exception.ErrorResponseDTO;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

/** Maps reporting failures via the shared JSON error contract. */
@RestControllerAdvice
public class GlobalExceptionHandler extends com.fintech.orgwise.common.exception.GlobalExceptionHandler {

    /**
     * <p><b>Precondition:</b> error and request are non-null.</p>
     * <p><b>Postcondition:</b> The caller receives a 502 error body; no snapshot is used.</p>
     *
     * @param error rejection received from an upstream API
     * @param request request to the report API
     * @return 502 when the source returns an unexpected redirect or client error
     */
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ErrorResponseDTO> handleSourceRejection(ResponseStatusException error,
                                                                  HttpServletRequest request) {
        return build(HttpStatus.BAD_GATEWAY, error.getReason(), request, null);
    }
}
