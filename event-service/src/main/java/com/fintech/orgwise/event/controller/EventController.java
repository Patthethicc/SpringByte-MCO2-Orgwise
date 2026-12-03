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

    /**
     * Creates the controller.
     *
     * <p><b>Precondition:</b> service is non-null.</p>
     * <p><b>Postcondition:</b> The controller is ready to serve event endpoints.</p>
     *
     * @param service event application service
     */
    public EventController(EventService service) {
        this.service = service;
    }

    /**
     * GET /api/v1/events: returns one page of events.
     *
     * <p><b>Precondition:</b> The caller has a valid bearer token.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @param page zero-based page number
     * @param size page size, 1 to 100
     * @return the page of events in the success envelope
     * @throws IllegalArgumentException if page or size is out of range (400)
     */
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

    /**
     * GET /api/v1/events/{id}: returns one event.
     *
     * <p><b>Precondition:</b> The caller has a valid bearer token.</p>
     * <p><b>Postcondition:</b> No state changes; an unknown ID results in 404.</p>
     *
     * @param id event ID
     * @return the event in the success envelope
     */
    @GetMapping("/{id}")
    @Operation(summary = "Get one event")
    public ApiResponseDTO<EventDTO> get(@PathVariable Long id) {
        return ApiResponseDTO.ok("Event retrieved.", service.get(id));
    }

    /**
     * POST /api/v1/events: creates an event with its planned budget.
     *
     * <p><b>Precondition:</b> The caller is a PRESIDENT or ADMIN; input passed bean validation.</p>
     * <p><b>Postcondition:</b> A new event exists with the given planned budget.</p>
     *
     * @param input validated event data; any ID is ignored
     * @return the created event in the success envelope, with status 201
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('PRESIDENT','ADMIN')")
    @Operation(summary = "Create an event", description = "President or admin only. Event expenses reserve this budget.")
    public ApiResponseDTO<EventDTO> create(@Valid @RequestBody EventDTO input) {
        return ApiResponseDTO.ok("Event created.", service.create(input));
    }

    /**
     * PUT /api/v1/events/{id}: replaces an event's details and planned budget.
     *
     * <p><b>Precondition:</b> The caller is a PRESIDENT or ADMIN; input passed bean validation.</p>
     * <p><b>Postcondition:</b> The event holds the new values, unless the budget would drop below
     * current reservations (409) or expense-service is unavailable for that check (503).</p>
     *
     * @param id event ID
     * @param input validated event data
     * @return the updated event in the success envelope
     */
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('PRESIDENT','ADMIN')")
    @Operation(summary = "Update an event", description = "President or admin only. Budget cannot drop below reserved expenses.")
    public ApiResponseDTO<EventDTO> update(
        @PathVariable Long id,
        @Valid @RequestBody EventDTO input
    ) {
        return ApiResponseDTO.ok("Event updated.", service.update(id, input));
    }

    /**
     * DELETE /api/v1/events/{id}: deletes an event that has no expense requests.
     *
     * <p><b>Precondition:</b> The caller is a PRESIDENT or ADMIN.</p>
     * <p><b>Postcondition:</b> The event is gone, unless expense requests reference it (409) or
     * expense-service is unavailable (503).</p>
     *
     * @param id event ID
     */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('PRESIDENT','ADMIN')")
    @Operation(summary = "Delete an event", description = "President or admin only. Events referenced by expenses cannot be deleted.")
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
