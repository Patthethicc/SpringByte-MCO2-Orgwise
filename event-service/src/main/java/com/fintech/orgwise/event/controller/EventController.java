package com.fintech.orgwise.event.controller;

import com.fintech.orgwise.event.dto.*;
import com.fintech.orgwise.event.service.EventService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/** Authenticated public event lifecycle API. */
@RestController
@RequestMapping("/api/v1/events")
@Tag(name = "Events", description = "Event lifecycle and planned budget")
@ApiResponses({
        @ApiResponse(responseCode = "400", description = "Invalid pagination or request body"),
        @ApiResponse(responseCode = "401", description = "Missing or invalid bearer token"),
        @ApiResponse(responseCode = "403", description = "Caller lacks the required role"),
        @ApiResponse(responseCode = "404", description = "Event not found"),
        @ApiResponse(responseCode = "409", description = "Event is referenced by expenses or its budget is too low"),
        @ApiResponse(responseCode = "503", description = "expense-service is unavailable")
})
public class EventController {

    private final EventService service;

    public EventController(EventService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "List events", description = "Paginated event list. Page is zero-based; size is 1 to 100.")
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
    @Operation(summary = "Get one event")
    public ApiResponseDTO<EventDTO> get(@PathVariable Long id) {
        return ApiResponseDTO.ok("Event retrieved.", service.get(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('PRESIDENT','ADMIN')")
    @Operation(summary = "Create an event", description = "President or admin only. Event expenses reserve this budget.")
    public ApiResponseDTO<EventDTO> create(@Valid @RequestBody EventDTO input) {
        return ApiResponseDTO.ok("Event created.", service.create(input));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('PRESIDENT','ADMIN')")
    @Operation(summary = "Update an event", description = "President or admin only. Budget cannot drop below reserved expenses.")
    public ApiResponseDTO<EventDTO> update(
        @PathVariable Long id,
        @Valid @RequestBody EventDTO input
    ) {
        return ApiResponseDTO.ok("Event updated.", service.update(id, input));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('PRESIDENT','ADMIN')")
    @Operation(summary = "Delete an event", description = "President or admin only. Events referenced by expenses cannot be deleted.")
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
