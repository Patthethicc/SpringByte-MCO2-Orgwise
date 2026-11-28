package com.fintech.orgwise.event.controller;

import com.fintech.orgwise.event.dto.EventBudgetDTO;
import com.fintech.orgwise.event.service.EventService;
import org.springframework.web.bind.annotation.*;

/**
 * Raw internal endpoint consumed by expense-service; returns 404 for unknown events.
 */
@RestController
@RequestMapping("/api/v1/internal/events")
public class InternalEventController {

    private final EventService service;

    public InternalEventController(EventService service) {
        this.service = service;
    }

    @GetMapping("/{id}")
    public EventBudgetDTO get(@PathVariable Long id) {
        return service.getBudget(id);
    }
}