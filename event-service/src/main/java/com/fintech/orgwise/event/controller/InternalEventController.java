package com.fintech.orgwise.event.controller;

import com.fintech.orgwise.event.dto.EventBudgetDTO;
import com.fintech.orgwise.event.service.EventService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

/**
 * Raw internal endpoint consumed by expense-service; returns 404 for unknown events.
 */
@RestController
@RequestMapping("/api/v1/internal/events")
@Tag(name = "Internal Events", description = "Service-to-service event budget lookups")
public class InternalEventController {

    private final EventService service;

    /**
     * Creates the controller.
     *
     * <p><b>Precondition:</b> service is non-null.</p>
     * <p><b>Postcondition:</b> The controller is ready to serve internal lookups.</p>
     *
     * @param service event application service
     */
    public InternalEventController(EventService service) {
        this.service = service;
    }

    /**
     * GET /api/v1/internal/events/{id}: returns the raw budget snapshot that expense-service uses
     * to check reservations.
     *
     * <p><b>Precondition:</b> The caller is another service presenting a valid bearer token.</p>
     * <p><b>Postcondition:</b> No state changes; an unknown ID results in 404.</p>
     *
     * @param id event ID
     * @return the event ID and planned budget, without the public envelope
     */
    @GetMapping("/{id}")
    @Operation(summary = "Internal event budget lookup by ID", description = "Returns the raw budget snapshot used by expense-service.")
    public EventBudgetDTO get(@PathVariable Long id) {
        return service.getBudget(id);
    }
}
