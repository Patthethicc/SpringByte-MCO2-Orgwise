package com.fintech.orgwise.reporting.repository;

import com.fintech.orgwise.reporting.entity.ReportSnapshot;
import com.fintech.orgwise.reporting.entity.ReportType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/** Stores complete snapshots in reporting's own schema. */
public interface ReportSnapshotRepository extends JpaRepository<ReportSnapshot, Long> {

    /**
     * Finds the newest complete report even if concurrent requests commit out of order.
     *
     * <p><b>Precondition:</b> reportType is non-null; eventId is null for the summary.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @param reportType type of report to recover
     * @param eventId event scope, or null for the organization summary
     * @return latest matching report when available
     */
    Optional<ReportSnapshot> findFirstByReportTypeAndEventIdOrderByGeneratedAtDescIdDesc(
            ReportType reportType, Long eventId);
}
