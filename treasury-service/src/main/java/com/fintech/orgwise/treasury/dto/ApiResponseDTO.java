package com.fintech.orgwise.treasury.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

/**
 * Success envelope for public endpoints, same shape as the MCO1 {@code ApiResponseDTO}.
 * Mirrors {@code com.fintech.orgwise.common.dto.ApiResponseDTO}; switch to the shared class once
 * {@code orgwise-common} is published.
 *
 * @param success   always {@code true} for this envelope (errors use {@code ErrorResponseDTO})
 * @param message   short human-readable message
 * @param data      payload
 * @param timestamp when the response was built
 * @param <T>       payload type
 */
@Schema(description = "Success envelope returned by treasury public endpoints")
public record ApiResponseDTO<T>(
        @Schema(description = "Always true for this envelope", example = "true") boolean success,
        @Schema(description = "Short human-readable message", example = "Treasury retrieved") String message,
        @Schema(description = "Response payload") T data,
        @Schema(description = "Time the response was built", example = "2026-12-02T10:15:30Z") Instant timestamp) {

    /**
     * Builds a success envelope stamped with the current time.
     *
     * <p><b>Precondition:</b> message is non-null.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @param message message to show
     * @param data    payload
     * @param <T>     payload type
     * @return a successful envelope
     */
    public static <T> ApiResponseDTO<T> ok(String message, T data) {
        return new ApiResponseDTO<>(true, message, data, Instant.now());
    }
}
