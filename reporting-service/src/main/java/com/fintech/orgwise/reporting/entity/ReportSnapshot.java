package com.fintech.orgwise.reporting.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;

import java.time.Instant;

/** An append-only copy of a complete report. */
@Entity
@Table(name = "report_snapshot", indexes = @Index(name = "ix_report_snapshot_latest",
        columnList = "report_type, event_id, generated_at, id"))
public class ReportSnapshot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "report_type", nullable = false, updatable = false)
    private ReportType reportType;

    @Column(name = "event_id", updatable = false)
    private Long eventId;

    @Column(name = "generated_at", nullable = false, updatable = false)
    private Instant generatedAt;

    // MySQL infers TINYTEXT for an unconstrained String LOB.
    @Lob
    @Column(nullable = false, updatable = false, columnDefinition = "LONGTEXT")
    private String payload;

    protected ReportSnapshot() {
    }

    /**
     * @param reportType report kind
     * @param eventId event ID for an event report, null for the organization summary
     * @param generatedAt original report generation time
     * @param payload full serialized response data
     */
    public ReportSnapshot(ReportType reportType, Long eventId, Instant generatedAt, String payload) {
        this.reportType = reportType;
        this.eventId = eventId;
        this.generatedAt = generatedAt;
        this.payload = payload;
    }

    /** @return saved report data */
    public String getPayload() {
        return payload;
    }
}
