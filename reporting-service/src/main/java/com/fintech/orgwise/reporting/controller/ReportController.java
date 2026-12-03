package com.fintech.orgwise.reporting.controller;

import com.fintech.orgwise.common.dto.ApiResponseDTO;
import com.fintech.orgwise.common.exception.ErrorResponseDTO;
import com.fintech.orgwise.reporting.dto.EventFinancialSummaryDTO;
import com.fintech.orgwise.reporting.dto.FinancialSummaryDTO;
import com.fintech.orgwise.reporting.service.ReportService;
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

/** Read-only reports for authorized officers. */
@RestController
@RequestMapping("/api/v1/reports")
@Tag(name = "Reports", description = "Organization and per-event financial summaries")
@ApiResponses({
        @ApiResponse(responseCode = "401", description = "Missing or invalid bearer token",
                content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
        @ApiResponse(responseCode = "403", description = "Caller lacks the required role",
                content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
        @ApiResponse(responseCode = "404", description = "Event not found",
                content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
        @ApiResponse(responseCode = "503", description = "An upstream service is unavailable",
                content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
})
public class ReportController {

    private final ReportService reports;

    /**
     * <p><b>Precondition:</b> reports is non-null.</p>
     * <p><b>Postcondition:</b> The controller is ready to serve report endpoints.</p>
     *
     * @param reports reads and refreshes report data
     */
    public ReportController(ReportService reports) {
        this.reports = reports;
    }

    /**
     * <p><b>Precondition:</b> The caller is an ADMIN, PRESIDENT or FINANCE_HEAD.</p>
     * <p><b>Postcondition:</b> A fresh summary was saved as a snapshot, or a saved one is returned
     * marked stale; otherwise 503.</p>
     *
     * @return organization summary with generation time and staleness
     */
    @GetMapping("/summary")
    @Operation(summary = "Get the organization financial summary",
            description = "Combines treasury, expense and event data. Falls back to the latest saved snapshot when a dependency is down.")
    public ApiResponseDTO<FinancialSummaryDTO> getSummary() {
        return ApiResponseDTO.ok("Organization report", reports.getSummary());
    }

    /**
     * <p><b>Precondition:</b> The caller is an ADMIN, PRESIDENT or FINANCE_HEAD.</p>
     * <p><b>Postcondition:</b> A fresh event report was saved as a snapshot, or a saved one is
     * returned marked stale; an unknown event gives 404.</p>
     *
     * @param id positive identifier from Event
     * @return the event's financial report with generation time and staleness
     */
    @GetMapping("/events/{id}")
    @Operation(summary = "Get one event's financial report",
            description = "Shows planned budget, disbursed amount and reserved amount for the event.")
    public ApiResponseDTO<EventFinancialSummaryDTO> getEventReport(@PathVariable long id) {
        return ApiResponseDTO.ok("Event report", reports.getEventReport(id));
    }
}
