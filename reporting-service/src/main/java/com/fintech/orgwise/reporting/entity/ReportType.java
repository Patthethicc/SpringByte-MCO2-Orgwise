package com.fintech.orgwise.reporting.entity;

import io.swagger.v3.oas.annotations.media.Schema;

/** Scope of the figures in a saved report. */
@Schema(description = "Scope of the figures in a saved report")
public enum ReportType {
    @Schema(description = "Organization-wide summary") SUMMARY,
    @Schema(description = "Single-event report") EVENT
}
