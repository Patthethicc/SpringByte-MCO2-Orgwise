package com.fintech.orgwise.identity.controller;

import com.fintech.orgwise.common.dto.ApiResponseDTO;
import com.fintech.orgwise.common.exception.ErrorResponseDTO;
import com.fintech.orgwise.common.security.CurrentOfficer;
import com.fintech.orgwise.identity.dto.LoginRequestDTO;
import com.fintech.orgwise.identity.dto.LoginResponseDTO;
import com.fintech.orgwise.identity.dto.OfficerDTO;
import com.fintech.orgwise.identity.dto.RegisterRequestDTO;
import com.fintech.orgwise.identity.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Public authentication endpoints: login, registration and the signed-in officer. */
@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Authentication", description = "Login, registration and current officer")
@ApiResponses({
        @ApiResponse(responseCode = "400", description = "Invalid request or validation failure",
                content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
        @ApiResponse(responseCode = "401", description = "Invalid credentials or missing bearer token",
                content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
        @ApiResponse(responseCode = "403", description = "Account is inactive",
                content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
        @ApiResponse(responseCode = "404", description = "Officer not found",
                content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
        @ApiResponse(responseCode = "409", description = "Username or email already exists",
                content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
})
public class AuthController {

    private final AuthService authService;

    /**
     * <p><b>Precondition:</b> authService is non-null.</p>
     * <p><b>Postcondition:</b> The controller is ready to serve authentication endpoints.</p>
     *
     * @param authService registration, login and JWT issuance
     */
    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    /**
     * {@code POST /api/v1/auth/login}: verifies credentials and returns a JWT.
     *
     * <p><b>Precondition:</b> request passed bean validation; no token is needed.</p>
     * <p><b>Postcondition:</b> No state changes; wrong credentials give 401 and a deactivated
     * account gives 403.</p>
     *
     * @param request username and password
     * @return 200 with the token and officer
     */
    @PostMapping("/login")
    @Operation(summary = "Sign in and receive a JWT")
    public ResponseEntity<ApiResponseDTO<LoginResponseDTO>> login(@Valid @RequestBody LoginRequestDTO request) {
        return ResponseEntity.ok(ApiResponseDTO.ok("Login successful", authService.login(request)));
    }

    /**
     * {@code POST /api/v1/auth/register}: creates an ASSOCIATE account and signs it in.
     *
     * <p><b>Precondition:</b> request passed bean validation; no token is needed.</p>
     * <p><b>Postcondition:</b> A new active ASSOCIATE exists and the response carries its token, or
     * 409 if the username or email is taken.</p>
     *
     * @param request registration data
     * @return 201 with the token and created officer
     */
    @PostMapping("/register")
    @Operation(summary = "Register an associate account")
    public ResponseEntity<ApiResponseDTO<LoginResponseDTO>> register(@Valid @RequestBody RegisterRequestDTO request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponseDTO.ok("Registration successful", authService.register(request)));
    }

    /**
     * {@code GET /api/v1/auth/me}: the officer behind the bearer token.
     *
     * <p><b>Precondition:</b> The caller has a valid bearer token.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @return 200 with the signed-in officer
     */
    @GetMapping("/me")
    @Operation(summary = "Get the signed-in officer")
    public ResponseEntity<ApiResponseDTO<OfficerDTO>> me() {
        return ResponseEntity.ok(ApiResponseDTO.ok("Officer retrieved",
                authService.current(CurrentOfficer.get().username())));
    }
}
