package com.fintech.orgwise.event.dto;

import java.time.Instant;

/** Standard successful response envelope aligned with the other Orgwise services. */
public record ApiResponseDTO<T>(
    boolean success,
    String message,
    T data,
    Instant timestamp
) {
    public static <T> ApiResponseDTO<T> ok(String message, T data) {
        return new ApiResponseDTO<>(true, message, data, Instant.now());
    }
}