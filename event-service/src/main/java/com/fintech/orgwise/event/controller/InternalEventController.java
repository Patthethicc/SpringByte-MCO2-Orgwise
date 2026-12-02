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

    public InternalEventController(EventService service) {
        this.service = service;
    }

    @GetMapping("/{id}")
    @Operation(summary = "Internal event budget lookup by ID", description = "Returns the raw budget snapshot used by expense-service.")
    public EventBudgetDTO get(@PathVariable Long id) {
        return service.getBudget(id);
    }
}
