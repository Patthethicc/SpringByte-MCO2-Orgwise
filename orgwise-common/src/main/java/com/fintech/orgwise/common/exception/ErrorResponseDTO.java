package com.fintech.orgwise.common.exception;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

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
@Schema(description = "Error body returned by every Orgwise service")
public record ErrorResponseDTO(
        @Schema(description = "When the error happened", example = "2026-12-02T10:15:30Z") Instant timestamp,
        @Schema(description = "HTTP status code", example = "404") int status,
        @Schema(description = "HTTP reason phrase", example = "Not Found") String error,
        @Schema(description = "Human-readable explanation", example = "Event 42 not found") String message,
        @Schema(description = "Request path", example = "/api/v1/events/42") String path,
        @Schema(description = "Optional extra data, e.g. field validation errors") Map<String, String> details) {
}
