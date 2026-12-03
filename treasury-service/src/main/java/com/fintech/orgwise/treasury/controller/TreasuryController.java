package com.fintech.orgwise.treasury.controller;

import com.fintech.orgwise.treasury.client.dto.ExpenseSnapshotDTO;
import com.fintech.orgwise.treasury.dto.ApiResponseDTO;
import com.fintech.orgwise.treasury.dto.TreasuryAccountDTO;
import com.fintech.orgwise.treasury.exception.ErrorResponseDTO;
import com.fintech.orgwise.treasury.service.TransferService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Treasury balance and the list of expenses waiting to be paid. */
@RestController
@RequestMapping("/api/v1/treasury")
@Tag(name = "Treasury", description = "Treasury balance and disbursement queue")
@ApiResponses({
        @ApiResponse(responseCode = "401", description = "Missing or invalid bearer token",
                content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
        @ApiResponse(responseCode = "403", description = "Caller lacks the required role",
                content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
        @ApiResponse(responseCode = "404", description = "Treasury account not found",
                content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
        @ApiResponse(responseCode = "503", description = "expense-service is unavailable",
                content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
})
public class TreasuryController {

    private final TransferService transferService;

    /**
     * <p><b>Precondition:</b> transferService is non-null.</p>
     * <p><b>Postcondition:</b> The controller is ready to serve treasury endpoints.</p>
     *
     * @param transferService ledger queries
     */
    public TreasuryController(TransferService transferService) {
        this.transferService = transferService;
    }

    /**
     * {@code GET /api/v1/treasury}: current balance. Finance head, president, admin.
     *
     * <p><b>Precondition:</b> The caller is a FINANCE_HEAD, PRESIDENT or ADMIN.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @return the main treasury account
     */
    @GetMapping
    @PreAuthorize("hasAnyRole('FINANCE_HEAD','PRESIDENT','ADMIN')")
    @Operation(summary = "Get the treasury balance")
    public ResponseEntity<ApiResponseDTO<TreasuryAccountDTO>> getTreasury() {
        return ResponseEntity.ok(ApiResponseDTO.ok("Treasury retrieved", transferService.getTreasuryAccount()));
    }

    /**
     * {@code GET /api/v1/treasury/disbursable}: approved expenses without an active transfer.
     * Finance head only. Returns 503 when expense-service is down.
     *
     * <p><b>Precondition:</b> The caller is a FINANCE_HEAD.</p>
     * <p><b>Postcondition:</b> No state changes; an expense-service outage results in 503.</p>
     *
     * @return expenses that can be disbursed now
     */
    @GetMapping("/disbursable")
    @PreAuthorize("hasRole('FINANCE_HEAD')")
    @Operation(summary = "List approved expenses waiting for disbursement")
    public ResponseEntity<ApiResponseDTO<List<ExpenseSnapshotDTO>>> getDisbursable() {
        return ResponseEntity.ok(ApiResponseDTO.ok("Disbursable expenses retrieved",
                transferService.getDisbursableExpenses()));
    }
}
