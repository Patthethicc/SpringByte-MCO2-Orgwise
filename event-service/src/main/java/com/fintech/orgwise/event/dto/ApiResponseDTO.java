package com.fintech.orgwise.event.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

/** Standard successful response envelope aligned with the other Orgwise services. */
@Schema(description = "Standard success envelope used by every public event endpoint")
public record ApiResponseDTO<T>(
    @Schema(description = "Always true for a success envelope", example = "true") boolean success,
    @Schema(description = "Short human-readable message", example = "Events retrieved.") String message,
    @Schema(description = "Response payload") T data,
    @Schema(description = "Time the response was built", example = "2026-12-02T10:15:30Z") Instant timestamp
) {
    public static <T> ApiResponseDTO<T> ok(String message, T data) {
        return new ApiResponseDTO<>(true, message, data, Instant.now());
    }
}
