package com.fintech.orgwise.common.dto;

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
public record ApiResponseDTO<T>(boolean success, String message, T data, Instant timestamp) {

    /**
     * Builds a successful envelope stamped with the current time.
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
