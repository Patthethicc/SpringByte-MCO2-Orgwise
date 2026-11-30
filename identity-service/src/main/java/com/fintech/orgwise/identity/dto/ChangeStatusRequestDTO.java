package com.fintech.orgwise.identity.dto;

import jakarta.validation.constraints.NotNull;

/**
 * Request body for activating or deactivating an officer.
 *
 * @param active {@code true} to allow sign-in, {@code false} to block it
 */
public record ChangeStatusRequestDTO(@NotNull(message = "Active flag is required") Boolean active) {
}
