package com.fintech.orgwise.expense.controller;

import com.fintech.orgwise.common.dto.ApiResponseDTO;
import com.fintech.orgwise.common.dto.PageResponseDTO;
import com.fintech.orgwise.common.security.JwtPrincipal;
import com.fintech.orgwise.expense.dto.*;
import com.fintech.orgwise.expense.entity.*;
import com.fintech.orgwise.expense.service.*;
import com.fintech.orgwise.common.exception.ErrorResponseDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

/** Public expense endpoints. */
@RestController
@RequestMapping("/api/v1/expenses")
@Tag(name = "Expenses", description = "Expense drafts, submission, approval and search")
@ApiResponses({
        @ApiResponse(responseCode = "400", description = "Invalid request or validation failure",
                content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
        @ApiResponse(responseCode = "401", description = "Missing or invalid bearer token",
                content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
        @ApiResponse(responseCode = "403", description = "Caller lacks the required role",
                content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
        @ApiResponse(responseCode = "404", description = "Expense or event not found",
                content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
        @ApiResponse(responseCode = "409", description = "Invalid state transition or budget conflict",
                content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
        @ApiResponse(responseCode = "503", description = "event-service or identity-service is unavailable",
                content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
})
public class ExpenseController {

    private final ExpenseService expenses;
    private final ExpenseQueryService queries;

    /**
     * Creates the controller.
     *
     * <p><b>Precondition:</b> Both arguments are non-null.</p>
     * <p><b>Postcondition:</b> The controller is ready to serve expense endpoints.</p>
     *
     * @param expenses expense service or storage
     * @param queries read service
     */
    public ExpenseController(ExpenseService expenses, ExpenseQueryService queries) {
        this.expenses = expenses;
        this.queries = queries;
    }

    /**
     * POST /api/v1/expenses: creates a draft. An event expense reserves its event's budget
     * immediately.
     *
     * <p><b>Precondition:</b> The caller is an active ASSOCIATE; dto passed bean validation.</p>
     * <p><b>Postcondition:</b> A DRAFT owned by the caller exists, or nothing changes (409 over
     * budget, 503 if event-service is down).</p>
     *
     * @param caller authenticated caller
     * @param dto request body
     * @return 201 with the new draft
     */
    @Operation(summary = "Create a draft", description = "Event expenses reserve event budget immediately.")
    @PostMapping
    @PreAuthorize("hasRole('ASSOCIATE')")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponseDTO<ExpenseResponseDTO> create(@AuthenticationPrincipal JwtPrincipal caller,
                                                     @Valid @RequestBody ExpenseRequestDTO dto) {
        return ApiResponseDTO.ok("Draft created", expenses.createDraft(caller, dto));
    }

    /**
     * PUT /api/v1/expenses/{id}: replaces the values of one of the caller's drafts.
     *
     * <p><b>Precondition:</b> The caller is an ASSOCIATE who owns the draft; dto passed bean
     * validation.</p>
     * <p><b>Postcondition:</b> The draft holds the new values and its reservation still fits the
     * event budget, or nothing changes.</p>
     *
     * @param caller authenticated caller
     * @param id expense ID
     * @param dto request body
     * @return the updated draft
     */
    @Operation(summary = "Update an owned draft")
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ASSOCIATE')")
    public ApiResponseDTO<ExpenseResponseDTO> update(@AuthenticationPrincipal JwtPrincipal caller,
                                                     @PathVariable Long id, @Valid @RequestBody ExpenseRequestDTO dto) {
        return ApiResponseDTO.ok("Draft updated", expenses.updateDraft(caller, id, dto));
    }

    /**
     * DELETE /api/v1/expenses/{id}: deletes one of the caller's drafts and releases its
     * reservation.
     *
     * <p><b>Precondition:</b> The caller is an ASSOCIATE who owns the draft.</p>
     * <p><b>Postcondition:</b> The draft is gone; a request that is no longer a draft is refused
     * with 409.</p>
     *
     * @param caller authenticated caller
     * @param id expense ID
     * @return an empty success envelope
     */
    @Operation(summary = "Delete an owned draft")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ASSOCIATE')")
    public ApiResponseDTO<Void> delete(@AuthenticationPrincipal JwtPrincipal caller, @PathVariable Long id) {
        expenses.deleteDraft(caller, id);
        return ApiResponseDTO.ok("Draft deleted", null);
    }

    /**
     * POST /api/v1/expenses/{id}/submit: sends a draft to the finance head.
     *
     * <p><b>Precondition:</b> The caller is an ASSOCIATE who owns the draft.</p>
     * <p><b>Postcondition:</b> The request is PENDING_FINANCE_APPROVAL with its stages set, and an
     * event expense still fits its budget.</p>
     *
     * @param caller authenticated caller
     * @param id expense ID
     * @return the submitted request
     */
    @Operation(summary = "Submit a draft")
    @PostMapping("/{id}/submit")
    @PreAuthorize("hasRole('ASSOCIATE')")
    public ApiResponseDTO<ExpenseResponseDTO> submit(@AuthenticationPrincipal JwtPrincipal caller, @PathVariable Long id) {
        return ApiResponseDTO.ok("Expense submitted", expenses.submit(caller, id));
    }

    /**
     * GET /api/v1/expenses/{id}: returns one of the caller's own requests.
     *
     * <p><b>Precondition:</b> The caller is an ASSOCIATE.</p>
     * <p><b>Postcondition:</b> No state changes; other officers' requests are reported as not
     * found.</p>
     *
     * @param caller authenticated caller
     * @param id expense ID
     * @return the caller's own request
     */
    @Operation(summary = "Get an owned expense request")
    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ASSOCIATE')")
    public ApiResponseDTO<ExpenseResponseDTO> get(@AuthenticationPrincipal JwtPrincipal caller, @PathVariable Long id) {
        return ApiResponseDTO.ok("Expense request", expenses.getOwned(caller, id));
    }

    /**
     * GET /api/v1/expenses: searches requests. Associates see their own; reviewers see only their
     * current queue.
     *
     * <p><b>Precondition:</b> The caller is an ASSOCIATE or a reviewer; page is at least 0 and size
     * is 1 to 100.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @param caller authenticated caller
     * @param page zero-based page
     * @param size page size, 1 to 100
     * @param type type filter
     * @param eventId event ID
     * @param requester requester username filter
     * @param status status to match
     * @param level level filter
     * @param fromDate first creation date
     * @param toDate last creation date
     * @return a page of own requests (associate) or the approval queue (reviewer)
     */
    @Operation(summary = "Search requests")
    @GetMapping
    @PreAuthorize("hasAnyRole('ASSOCIATE','FINANCE_HEAD','OPERATIONS_HEAD','PRESIDENT')")
    public ApiResponseDTO<PageResponseDTO<ExpenseResponseDTO>> search(
            @AuthenticationPrincipal JwtPrincipal caller,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) ExpenseType type,
            @RequestParam(required = false) Long eventId,
            @RequestParam(required = false) String requester,
            @RequestParam(required = false) ExpenseStatus status,
            @RequestParam(required = false) ExpenseLevel level,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate) {
        return ApiResponseDTO.ok("Expense requests", queries.search(caller, page, size, type, eventId, requester,
                status, level, fromDate, toDate));
    }

    /**
     * POST /api/v1/expenses/{id}/decision: approves or rejects the request at the caller's stage.
     *
     * <p><b>Precondition:</b> The caller is the active reviewer for the request's current stage and
     * did not request it; dto passed bean validation.</p>
     * <p><b>Postcondition:</b> The stage is recorded with the caller, time and comment, and the
     * request moves to its next status; a rejection is final.</p>
     *
     * @param caller authenticated caller
     * @param id expense ID
     * @param dto request body
     * @return the request after the decision
     */
    @Operation(summary = "Approve or reject at the current stage", description = "Rejected requests are final.")
    @PostMapping("/{id}/decision")
    @PreAuthorize("hasAnyRole('FINANCE_HEAD','OPERATIONS_HEAD','PRESIDENT')")
    public ApiResponseDTO<ExpenseResponseDTO> decide(@AuthenticationPrincipal JwtPrincipal caller,
                                                     @PathVariable Long id, @Valid @RequestBody DecisionDTO dto) {
        return ApiResponseDTO.ok("Decision recorded", expenses.decide(caller, id, dto));
    }
}
