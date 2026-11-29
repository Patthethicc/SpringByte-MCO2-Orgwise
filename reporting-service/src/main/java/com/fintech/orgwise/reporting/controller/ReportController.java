package com.fintech.orgwise.reporting.controller;

import com.fintech.orgwise.common.dto.ApiResponseDTO;
import com.fintech.orgwise.reporting.dto.EventFinancialSummaryDTO;
import com.fintech.orgwise.reporting.dto.FinancialSummaryDTO;
import com.fintech.orgwise.reporting.service.ReportService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Read-only reports for authorized officers. */
@RestController
@RequestMapping("/api/v1/reports")
public class ReportController {

    private final ReportService reports;

    /** @param reports reads and refreshes report data */
    public ReportController(ReportService reports) {
        this.reports = reports;
    }

    /**
     * @return organization summary with generation time and staleness
     */
    @GetMapping("/summary")
    public ApiResponseDTO<FinancialSummaryDTO> getSummary() {
        return ApiResponseDTO.ok("Organization report", reports.getSummary());
    }

    /**
     * @param id positive identifier from Event
     * @return the event's financial report with generation time and staleness
     */
    @GetMapping("/events/{id}")
    public ApiResponseDTO<EventFinancialSummaryDTO> getEventReport(@PathVariable long id) {
        return ApiResponseDTO.ok("Event report", reports.getEventReport(id));
    }
}
