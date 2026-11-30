package com.fintech.orgwise.reporting.service;

import com.fintech.orgwise.reporting.entity.ReportSnapshot;
import com.fintech.orgwise.reporting.entity.ReportType;
import com.fintech.orgwise.reporting.repository.ReportSnapshotRepository;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.Optional;

/** Writes complete reports and retrieves the latest one within the same report scope. */
@Service
public class SnapshotService {

    private final ReportSnapshotRepository repository;
    private final ObjectMapper objectMapper;

    /**
     * @param repository reporting's snapshot store
     * @param objectMapper shared JSON codec
     */
    public SnapshotService(ReportSnapshotRepository repository, ObjectMapper objectMapper) {
        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    /**
     * Appends a complete report after all sources have returned usable data.
     *
     * @param type report type
     * @param eventId positive event ID for an event report, null for a summary
     * @param generatedAt original report generation time
     * @param report report DTO to serialize and store
     */
    public void save(ReportType type, Long eventId, Instant generatedAt, Object report) {
        repository.save(new ReportSnapshot(type, eventId, generatedAt, objectMapper.writeValueAsString(report)));
    }

    /**
     * Restores the latest persisted response for this report key.
     *
     * @param type report type
     * @param eventId positive event ID for an event report, null for a summary
     * @param reportClass class of the saved DTO
     * @param <T> type of report being restored
     * @return matching report, or empty if this report has never been built
     */
    public <T> Optional<T> latest(ReportType type, Long eventId, Class<T> reportClass) {
        return repository.findFirstByReportTypeAndEventIdOrderByGeneratedAtDescIdDesc(type, eventId)
                .map(snapshot -> objectMapper.readValue(snapshot.getPayload(), reportClass));
    }
}
