package com.fintech.orgwise.identity.controller;

import com.fintech.orgwise.common.dto.ApiResponseDTO;
import com.fintech.orgwise.common.exception.ErrorResponseDTO;
import com.fintech.orgwise.common.security.CurrentOfficer;
import com.fintech.orgwise.identity.dto.OfficerDTO;
import com.fintech.orgwise.identity.service.OfficerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Officer endpoints available to every signed-in role. */
@RestController
@RequestMapping("/api/v1/officers")
@Tag(name = "Officers", description = "Signed-in officer profile")
@ApiResponses({
        @ApiResponse(responseCode = "401", description = "Missing or invalid bearer token",
                content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
        @ApiResponse(responseCode = "404", description = "Officer not found",
                content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
})
public class OfficerController {

    private final OfficerService officerService;

    /**
     * <p><b>Precondition:</b> officerService is non-null.</p>
     * <p><b>Postcondition:</b> The controller is ready to serve the profile endpoint.</p>
     *
     * @param officerService officer directory
     */
    public OfficerController(OfficerService officerService) {
        this.officerService = officerService;
    }

    /**
     * {@code GET /api/v1/officers/me}: the signed-in officer's profile.
     *
     * <p><b>Precondition:</b> The caller has a valid bearer token.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @return 200 with the officer
     */
    @GetMapping("/me")
    @Operation(summary = "Get the signed-in officer's profile")
    public ResponseEntity<ApiResponseDTO<OfficerDTO>> me() {
        return ResponseEntity.ok(ApiResponseDTO.ok("Officer retrieved",
                officerService.me(CurrentOfficer.get().username())));
    }
}
