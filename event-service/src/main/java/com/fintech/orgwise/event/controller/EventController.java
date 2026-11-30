package com.fintech.orgwise.event.controller;

import com.fintech.orgwise.event.dto.*;
import com.fintech.orgwise.event.service.EventService;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/** Authenticated public event lifecycle API. */
@RestController
@RequestMapping("/api/v1/events")
public class EventController {

    private final EventService service;

    public EventController(EventService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponseDTO<PageResponseDTO<EventDTO>> list(
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "10") int size
    ) {
        if (page < 0 || size < 1 || size > 100) {
            throw new IllegalArgumentException("page must be >= 0 and size must be between 1 and 100");
        }
        return ApiResponseDTO.ok(
            "Events retrieved.",
            PageResponseDTO.from(service.list(PageRequest.of(page, size)))
        );
    }

    @GetMapping("/{id}")
    public ApiResponseDTO<EventDTO> get(@PathVariable Long id) {
        return ApiResponseDTO.ok("Event retrieved.", service.get(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('PRESIDENT','ADMIN')")
    public ApiResponseDTO<EventDTO> create(@Valid @RequestBody EventDTO input) {
        return ApiResponseDTO.ok("Event created.", service.create(input));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('PRESIDENT','ADMIN')")
    public ApiResponseDTO<EventDTO> update(
        @PathVariable Long id,
        @Valid @RequestBody EventDTO input
    ) {
        return ApiResponseDTO.ok("Event updated.", service.update(id, input));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('PRESIDENT','ADMIN')")
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}