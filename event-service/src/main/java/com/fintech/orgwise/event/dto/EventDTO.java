package com.fintech.orgwise.event.dto;

import com.fintech.orgwise.event.entity.Event;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Public event representation and validated create/update input.
 */
@Schema(description = "Public event representation and the body accepted by create and update")
public record EventDTO(
    @Schema(description = "Event ID, ignored on create", example = "42", accessMode = Schema.AccessMode.READ_ONLY) Long id,
    @Schema(description = "Event name", example = "Annual General Assembly", maxLength = 120) @NotBlank @Size(max = 120) String name,
    @Schema(description = "Event description", example = "Year-end assembly for all officers", maxLength = 2000) @Size(max = 2000) String description,
    @Schema(description = "Event venue", example = "Main Auditorium", maxLength = 180) @NotBlank @Size(max = 180) String location,
    @Schema(description = "Date the event takes place", example = "2026-12-15") @NotNull LocalDate eventDate,
    @Schema(description = "Planned budget in PHP, greater than zero", example = "50000.00") @NotNull
    @DecimalMin(value = "0.0", inclusive = false)
    @Digits(integer = 12, fraction = 2)
    BigDecimal plannedBudget
) {
    /**
     * Converts an event entity to its public representation.
     *
     * <p><b>Precondition:</b> e is non-null.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @param e event to convert
     * @return the event's data
     */
    public static EventDTO from(Event e) {
        return new EventDTO(
            e.getId(),
            e.getName(),
            e.getDescription(),
            e.getLocation(),
            e.getEventDate(),
            e.getPlannedBudget()
        );
    }
}
