package com.fintech.orgwise.event.dto;

import com.fintech.orgwise.event.entity.Event;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Public event representation and validated create/update input.
 */
public record EventDTO(
    Long id,
    @NotBlank @Size(max = 120) String name,
    @Size(max = 2000) String description,
    @NotBlank @Size(max = 180) String location,
    @NotNull LocalDate eventDate,
    @NotNull
    @DecimalMin(value = "0.0", inclusive = false)
    @Digits(integer = 12, fraction = 2)
    BigDecimal plannedBudget
) {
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