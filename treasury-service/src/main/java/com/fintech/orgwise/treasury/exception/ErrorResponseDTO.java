package com.fintech.orgwise.treasury.exception;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.Map;

/**
 * Error body returned by every treasury endpoint. Same shape as the MCO1
 * {@code ErrorResponseDTO} so the frontend can handle errors from all services the same way.
 *
 * @param timestamp when the error happened
 * @param status    HTTP status code
 * @param error     HTTP reason phrase
 * @param message   human-readable explanation
 * @param path      request path
 * @param details   optional extra data, e.g. field validation errors or the transfer reference
 */
@JsonInclude(JsonInclude.Include.NON_EMPTY)
@Schema(description = "Error body returned by every treasury endpoint")
public record ErrorResponseDTO(
        @Schema(description = "When the error happened", example = "2026-12-02T10:15:30Z") Instant timestamp,
        @Schema(description = "HTTP status code", example = "409") int status,
        @Schema(description = "HTTP reason phrase", example = "Conflict") String error,
        @Schema(description = "Human-readable explanation", example = "Insufficient treasury balance") String message,
        @Schema(description = "Request path", example = "/api/v1/transfers") String path,
        @Schema(description = "Optional extra data, e.g. field validation errors or the transfer reference") Map<String, String> details) {
}
