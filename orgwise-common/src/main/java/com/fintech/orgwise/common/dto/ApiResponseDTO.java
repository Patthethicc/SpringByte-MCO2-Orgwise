package com.fintech.orgwise.common.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

/**
 * Success envelope returned by every public Orgwise endpoint.
 *
 * <p>Keeping the envelope in {@code orgwise-common} means the React SPA can unwrap
 * {@code response.data.data} for every service instead of special-casing each one.</p>
 *
 * @param success   always {@code true} for this envelope (errors use {@code ErrorResponseDTO})
 * @param message   short human-readable message
 * @param data      payload
 * @param timestamp when the response was built
 * @param <T>       payload type
 */
@Schema(description = "Success envelope returned by every public Orgwise endpoint")
public record ApiResponseDTO<T>(
        @Schema(description = "Always true for this envelope", example = "true") boolean success,
        @Schema(description = "Short human-readable message", example = "Officers retrieved") String message,
        @Schema(description = "Response payload") T data,
        @Schema(description = "Time the response was built", example = "2026-12-02T10:15:30Z") Instant timestamp) {

    /**
     * Builds a successful envelope stamped with the current time.
     *
     * <p><b>Precondition:</b> message is non-null.</p>
     * <p><b>Postcondition:</b> Returns a new envelope with success true and the current time; no
     * other state changes.</p>
     *
     * @param message message to show to the caller
     * @param data    payload, may be {@code null}
     * @param <T>     payload type
     * @return a successful envelope
     */
    public static <T> ApiResponseDTO<T> ok(String message, T data) {
        return new ApiResponseDTO<>(true, message, data, Instant.now());
    }
}
