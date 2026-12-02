package com.fintech.orgwise.identity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/**
 * Request body for activating or deactivating an officer.
 *
 * @param active {@code true} to allow sign-in, {@code false} to block it
 */
@Schema(description = "Request body for activating or deactivating an officer")
public record ChangeStatusRequestDTO(
        @Schema(description = "True to allow sign-in, false to block it", example = "true") @NotNull(message = "Active flag is required") Boolean active) {
}
