package com.fintech.orgwise.common.exception;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.util.Map;

/**
 * Error body returned by every Orgwise service, matching the MCO1 {@code ErrorResponseDTO}.
 *
 * @param timestamp when the error happened
 * @param status    HTTP status code
 * @param error     HTTP reason phrase
 * @param message   human-readable explanation
 * @param path      request path
 * @param details   optional extra data, e.g. field validation errors
 */
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public record ErrorResponseDTO(Instant timestamp, int status, String error, String message, String path,
                               Map<String, String> details) {
}
