package com.fintech.orgwise.identity.controller;

import com.fintech.orgwise.common.dto.ApiResponseDTO;
import com.fintech.orgwise.common.dto.PageResponseDTO;
import com.fintech.orgwise.common.exception.ErrorResponseDTO;
import com.fintech.orgwise.common.security.CurrentOfficer;
import com.fintech.orgwise.identity.dto.ChangeRoleRequestDTO;
import com.fintech.orgwise.identity.dto.ChangeStatusRequestDTO;
import com.fintech.orgwise.identity.dto.CreateOfficerRequestDTO;
import com.fintech.orgwise.identity.dto.OfficerDTO;
import com.fintech.orgwise.identity.entity.Role;
import com.fintech.orgwise.identity.service.OfficerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Admin-only officer management: list, inspect, create, change role and activate/deactivate. */
@RestController
@RequestMapping("/api/v1/admin/officers")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin Officers", description = "Officer directory management (ADMIN only)")
@ApiResponses({
        @ApiResponse(responseCode = "400", description = "Invalid request or validation failure",
                content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
        @ApiResponse(responseCode = "401", description = "Missing or invalid bearer token",
                content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
        @ApiResponse(responseCode = "403", description = "Caller is not an admin",
                content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
        @ApiResponse(responseCode = "404", description = "Officer not found",
                content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
        @ApiResponse(responseCode = "409", description = "Username or email already exists",
                content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
})
public class AdminOfficerController {

    private final OfficerService officerService;

    /**
     * <p><b>Precondition:</b> officerService is non-null.</p>
     * <p><b>Postcondition:</b> The controller is ready to serve admin officer endpoints.</p>
     *
     * @param officerService officer directory
     */
    public AdminOfficerController(OfficerService officerService) {
        this.officerService = officerService;
    }

    /**
     * {@code GET /api/v1/admin/officers}: paginated directory with optional filters.
     *
     * <p><b>Precondition:</b> The caller is an authenticated ADMIN; role, if given, names a valid
     * role.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @param search case-insensitive fragment of username, name or email
     * @param role   role filter
     * @param active activation filter
     * @param pageable page request, 20 per page by default
     * @return 200 with the matching page
     */
    @GetMapping
    @Operation(summary = "List and filter officers")
    public ResponseEntity<ApiResponseDTO<PageResponseDTO<OfficerDTO>>> list(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String role,
            @RequestParam(required = false) Boolean active,
            @PageableDefault(size = 20) Pageable pageable) {
        Role roleFilter = role == null || role.isBlank() ? null : Role.from(role);
        return ResponseEntity.ok(ApiResponseDTO.ok("Officers retrieved",
                officerService.list(search, roleFilter, active, pageable)));
    }

    /**
     * {@code GET /api/v1/admin/officers/{id}}: one officer.
     *
     * <p><b>Precondition:</b> The caller is an authenticated ADMIN.</p>
     * <p><b>Postcondition:</b> No state changes; an unknown ID results in 404.</p>
     *
     * @param id officer ID
     * @return 200 with the officer
     */
    @GetMapping("/{id}")
    @Operation(summary = "Get one officer")
    public ResponseEntity<ApiResponseDTO<OfficerDTO>> get(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponseDTO.ok("Officer retrieved", officerService.getById(id)));
    }

    /**
     * {@code POST /api/v1/admin/officers}: creates an officer with an explicit role.
     *
     * <p><b>Precondition:</b> The caller is an authenticated ADMIN; request passed bean
     * validation.</p>
     * <p><b>Postcondition:</b> A new active officer with the requested role exists, or 409 if the
     * username or email is taken.</p>
     *
     * @param request officer data
     * @return 201 with the created officer
     */
    @PostMapping
    @Operation(summary = "Create an officer with a role")
    public ResponseEntity<ApiResponseDTO<OfficerDTO>> create(@Valid @RequestBody CreateOfficerRequestDTO request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponseDTO.ok("Officer created", officerService.create(request)));
    }

    /**
     * {@code PATCH /api/v1/admin/officers/{id}/role}: changes an officer's role.
     *
     * <p><b>Precondition:</b> The caller is an authenticated ADMIN; request passed bean
     * validation.</p>
     * <p><b>Postcondition:</b> The officer has the new role, unless that would remove the caller's
     * own admin role or the last active admin (409).</p>
     *
     * @param id      officer ID
     * @param request new role
     * @return 200 with the updated officer
     */
    @PatchMapping("/{id}/role")
    @Operation(summary = "Change an officer's role")
    public ResponseEntity<ApiResponseDTO<OfficerDTO>> changeRole(@PathVariable Long id,
                                                                 @Valid @RequestBody ChangeRoleRequestDTO request) {
        return ResponseEntity.ok(ApiResponseDTO.ok("Role updated",
                officerService.changeRole(id, request.role(), CurrentOfficer.get().username())));
    }

    /**
     * {@code PATCH /api/v1/admin/officers/{id}/status}: activates or deactivates an officer.
     *
     * <p><b>Precondition:</b> The caller is an authenticated ADMIN; request passed bean
     * validation.</p>
     * <p><b>Postcondition:</b> The officer has the requested active state, unless the caller would
     * lock themselves out or remove the last active admin (409).</p>
     *
     * @param id      officer ID
     * @param request desired active state
     * @return 200 with the updated officer
     */
    @PatchMapping("/{id}/status")
    @Operation(summary = "Activate or deactivate an officer")
    public ResponseEntity<ApiResponseDTO<OfficerDTO>> changeStatus(
            @PathVariable Long id, @Valid @RequestBody ChangeStatusRequestDTO request) {
        return ResponseEntity.ok(ApiResponseDTO.ok(Boolean.TRUE.equals(request.active())
                        ? "Officer activated" : "Officer deactivated",
                officerService.setActive(id, Boolean.TRUE.equals(request.active()), CurrentOfficer.get().username())));
    }
}
