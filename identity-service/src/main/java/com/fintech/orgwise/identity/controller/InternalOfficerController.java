package com.fintech.orgwise.identity.controller;

import com.fintech.orgwise.identity.dto.OfficerDTO;
import com.fintech.orgwise.identity.service.OfficerService;
import com.fintech.orgwise.common.exception.ErrorResponseDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Internal officer lookups used by other services through Feign.
 *
 * <p>Responses are raw {@link OfficerDTO} JSON, not the public envelope, matching the contract
 * in {@code docs/internal-api-contracts.md}. The gateway blocks {@code /api/v1/internal/**}
 * from outside; inside the network the caller's JWT (or a SERVICE token) is required.</p>
 */
@RestController
@RequestMapping("/api/v1/internal/officers")
@Tag(name = "Internal Officers", description = "Service-to-service officer snapshots")
@ApiResponses({
        @ApiResponse(responseCode = "401", description = "Missing or invalid bearer token",
                content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
        @ApiResponse(responseCode = "403", description = "Caller lacks the required role",
                content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
        @ApiResponse(responseCode = "404", description = "Officer not found",
                content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
})
public class InternalOfficerController {

    private final OfficerService officerService;

    /**
     * <p><b>Precondition:</b> officerService is non-null.</p>
     * <p><b>Postcondition:</b> The controller is ready to serve internal officer lookups.</p>
     *
     * @param officerService officer directory
     */
    public InternalOfficerController(OfficerService officerService) {
        this.officerService = officerService;
    }

    /**
     * {@code GET /api/v1/internal/officers/{username}}: officer snapshot by login name.
     *
     * <p><b>Precondition:</b> The caller is another service presenting a valid user or SERVICE
     * token.</p>
     * <p><b>Postcondition:</b> No state changes; an unknown username results in 404.</p>
     *
     * @param username login name
     * @return 200 with the officer
     */
    @GetMapping("/{username}")
    @Operation(summary = "Internal officer lookup by username")
    public OfficerDTO byUsername(@PathVariable String username) {
        return officerService.getByUsername(username);
    }

    /**
     * {@code GET /api/v1/internal/officers/by-id/{id}}: officer snapshot by ID.
     *
     * <p><b>Precondition:</b> The caller is another service presenting a valid user or SERVICE
     * token.</p>
     * <p><b>Postcondition:</b> No state changes; an unknown ID results in 404.</p>
     *
     * @param id officer ID
     * @return 200 with the officer
     */
    @GetMapping("/by-id/{id}")
    @Operation(summary = "Internal officer lookup by ID")
    public OfficerDTO byId(@PathVariable Long id) {
        return officerService.getById(id);
    }
}
