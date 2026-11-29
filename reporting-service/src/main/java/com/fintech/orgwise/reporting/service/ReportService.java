package com.fintech.orgwise.reporting.service;

import com.fintech.orgwise.common.dto.ApiResponseDTO;
import com.fintech.orgwise.common.dto.PageResponseDTO;
import com.fintech.orgwise.common.exception.ServiceUnavailableException;
import com.fintech.orgwise.reporting.client.EventClient;
import com.fintech.orgwise.reporting.client.ExpenseClient;
import com.fintech.orgwise.reporting.client.TreasuryClient;
import com.fintech.orgwise.reporting.client.dto.EventBudgetDTO;
import com.fintech.orgwise.reporting.client.dto.ExpenseAggregateDTO;
import com.fintech.orgwise.reporting.client.dto.ExpenseAggregateDTO.EventExpenseAggregate;
import com.fintech.orgwise.reporting.client.dto.TreasuryAggregateDTO;
import com.fintech.orgwise.reporting.client.dto.TreasuryAggregateDTO.EventDisbursement;
import com.fintech.orgwise.reporting.dto.EventFinancialSummaryDTO;
import com.fintech.orgwise.reporting.dto.FinancialSummaryDTO;
import com.fintech.orgwise.reporting.dto.FinancialSummaryDTO.EventAmounts;
import com.fintech.orgwise.reporting.entity.ReportType;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Assembles organization-wide financial figures from the services that own them. */
@Service
public class ReportService {

    private static final int EVENT_PAGE_SIZE = 100;

    private final EventClient eventClient;
    private final ExpenseClient expenseClient;
    private final TreasuryClient treasuryClient;
    private final SnapshotService snapshots;

    /**
     * @param eventClient source of planned budgets
     * @param expenseClient source of approved unpaid amounts
     * @param treasuryClient source of cash balance and completed disbursements
     * @param snapshots complete reports saved by this service
     */
    public ReportService(EventClient eventClient, ExpenseClient expenseClient,
                         TreasuryClient treasuryClient, SnapshotService snapshots) {
        this.eventClient = eventClient;
        this.expenseClient = expenseClient;
        this.treasuryClient = treasuryClient;
        this.snapshots = snapshots;
    }

    /**
     * Refreshes the organization report after the caller has been authorized.
     *
     * @return fresh figures or the latest complete summary from a previous read
     * @throws ServiceUnavailableException when a dependency is down and no summary exists
     */
    public FinancialSummaryDTO getSummary() {
        FinancialSummaryDTO report;
        try {
            List<EventBudgetDTO> events = getEvents();
            ExpenseAggregateDTO expenses = expenseClient.getAggregate();
            requireComplete(expenses != null, "expense-service");
            BigDecimal totalReserved = approvedUnpaid(expenses.approved(), expenses.disbursed());

            TreasuryAggregateDTO treasury = getTreasury();
            Map<Long, BigDecimal> disbursedByEvent = disbursements(treasury.byEvent());
            List<EventAmounts> eventAmounts = events.stream()
                    .map(event -> new EventAmounts(event.id(), event.name(), event.plannedBudget(),
                            disbursedByEvent.getOrDefault(event.id(), BigDecimal.ZERO), eventReservation(event.id())))
                    .toList();

            BigDecimal plannedBudget = eventAmounts.stream().map(EventAmounts::plannedBudget)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            report = new FinancialSummaryDTO(treasury.balance(), treasury.currency(), plannedBudget,
                    treasury.totalDisbursed(), totalReserved, eventAmounts, generatedAt(), false);
        } catch (ServiceUnavailableException outage) {
            return snapshots.latest(ReportType.SUMMARY, null, FinancialSummaryDTO.class)
                    .map(FinancialSummaryDTO::asStale)
                    .orElseThrow(() -> outage);
        }

        snapshots.save(ReportType.SUMMARY, null, report.generatedAt(), report);
        return report;
    }

    /**
     * Refreshes a report for one event after the caller has been authorized.
     *
     * @param eventId positive event ID
     * @return fresh figures or the latest complete report for this event
     * @throws IllegalArgumentException if the event ID is not positive
     * @throws ServiceUnavailableException when a dependency is down and this event has no saved report
     */
    public EventFinancialSummaryDTO getEventReport(long eventId) {
        if (eventId <= 0) {
            throw new IllegalArgumentException("Event ID must be positive");
        }

        EventFinancialSummaryDTO report;
        try {
            // Resolve the event first so a confirmed 404 takes precedence over an outage elsewhere.
            EventBudgetDTO event = eventBody(eventClient.getEvent(eventId));
            checkEvent(event);
            requireComplete(event.id() == eventId, "event-service");

            BigDecimal reserved = eventReservation(eventId);
            TreasuryAggregateDTO treasury = getTreasury();
            BigDecimal disbursed = disbursements(treasury.byEvent()).getOrDefault(eventId, BigDecimal.ZERO);
            report = new EventFinancialSummaryDTO(eventId, event.name(), event.plannedBudget(), disbursed,
                    reserved, treasury.currency(), generatedAt(), false);
        } catch (ServiceUnavailableException outage) {
            return snapshots.latest(ReportType.EVENT, eventId, EventFinancialSummaryDTO.class)
                    .map(EventFinancialSummaryDTO::asStale)
                    .orElseThrow(() -> outage);
        }

        snapshots.save(ReportType.EVENT, eventId, report.generatedAt(), report);
        return report;
    }

    /** @return every page of valid event budgets ordered by event ID */
    private List<EventBudgetDTO> getEvents() {
        PageResponseDTO<EventBudgetDTO> firstPage = getEventPage(0);
        List<EventBudgetDTO> events = new ArrayList<>(firstPage.content());
        for (int page = 1; page < firstPage.totalPages(); page++) {
            PageResponseDTO<EventBudgetDTO> laterPage = getEventPage(page);
            requireComplete(firstPage.totalElements() == laterPage.totalElements(), "event-service");
            events.addAll(laterPage.content());
        }
        requireComplete(events.size() == firstPage.totalElements(), "event-service");

        Set<Long> eventIds = new HashSet<>();
        for (EventBudgetDTO event : events) {
            checkEvent(event);
            requireComplete(eventIds.add(event.id()), "event-service");
        }
        events.sort(Comparator.comparingLong(EventBudgetDTO::id));
        return events;
    }

    /**
     * @param page expected zero-based page index
     * @return one complete page of Event's budget data
     */
    private PageResponseDTO<EventBudgetDTO> getEventPage(int page) {
        PageResponseDTO<EventBudgetDTO> result = eventBody(eventClient.getEvents(page, EVENT_PAGE_SIZE));
        requireComplete(result.page() == page && result.size() == EVENT_PAGE_SIZE
                && result.content() != null && result.content().size() <= EVENT_PAGE_SIZE
                && result.totalElements() >= 0 && result.totalPages() >= 0, "event-service");

        // Compare to the reported total to reject truncated pages before they become a saved report.
        long expectedPageCount = result.totalElements() == 0 ? 0 : (result.totalElements() - 1) / EVENT_PAGE_SIZE + 1;
        long expectedItems = Math.min(EVENT_PAGE_SIZE, result.totalElements() - (long) page * EVENT_PAGE_SIZE);
        requireComplete(result.totalPages() == expectedPageCount && result.content().size() == expectedItems,
                "event-service");
        return result;
    }

    /**
     * @param eventId positive event ID already verified with Event
     * @return approved but unpaid amount, or zero when this event has no approved expenses
     */
    private BigDecimal eventReservation(long eventId) {
        EventExpenseAggregate aggregate = expenseClient.getEventAggregate(eventId);
        requireComplete(aggregate != null && aggregate.eventId() != null && aggregate.eventId() == eventId,
                "expense-service");
        return approvedUnpaid(aggregate.approved(), aggregate.disbursed());
    }

    /**
     * @param approved value including expenses already marked disbursed by Expense
     * @param disbursed amount already marked disbursed by Expense
     * @return approved unpaid commitments
     */
    private static BigDecimal approvedUnpaid(BigDecimal approved, BigDecimal disbursed) {
        requireComplete(hasAmount(approved) && hasAmount(disbursed)
                && approved.compareTo(disbursed) >= 0, "expense-service");
        return approved.subtract(disbursed);
    }

    /** @return validated organization amounts and rows from Treasury */
    private TreasuryAggregateDTO getTreasury() {
        TreasuryAggregateDTO treasury = treasuryClient.getAggregate();
        requireComplete(treasury != null && hasAmount(treasury.balance()) && hasAmount(treasury.totalDisbursed())
                && treasury.currency() != null && treasury.currency().matches("[A-Z]{3}"), "treasury-service");
        return treasury;
    }

    /**
     * @param rows Treasury's list of event-linked completed disbursements
     * @return completed amounts indexed by event ID
     */
    private static Map<Long, BigDecimal> disbursements(List<EventDisbursement> rows) {
        requireComplete(rows != null, "treasury-service");
        Map<Long, BigDecimal> amounts = new HashMap<>();
        for (EventDisbursement row : rows) {
            requireComplete(row != null && row.eventId() != null && row.eventId() > 0
                    && hasAmount(row.totalDisbursed()), "treasury-service");
            requireComplete(amounts.putIfAbsent(row.eventId(), row.totalDisbursed()) == null, "treasury-service");
        }
        return amounts;
    }

    /**
     * @param response Event's public response envelope
     * @param <T> expected payload type
     * @return usable Event response body
     */
    private static <T> T eventBody(ApiResponseDTO<T> response) {
        requireComplete(response != null && response.success() && response.data() != null, "event-service");
        return response.data();
    }

    /** @param event event identity, name and budget to validate before joining its figures */
    private static void checkEvent(EventBudgetDTO event) {
        requireComplete(event != null && event.id() != null && event.id() > 0
                && event.name() != null && !event.name().isBlank() && hasAmount(event.plannedBudget()),
                "event-service");
    }

    /**
     * @param amount monetary value supplied by a source
     * @return true if the value is present and nonnegative
     */
    private static boolean hasAmount(BigDecimal amount) {
        return amount != null && amount.signum() >= 0;
    }

    /**
     * @param valid whether the source provided a complete usable result
     * @param source name of the service supplying the result
     * @throws ServiceUnavailableException if any required report data is unavailable
     */
    private static void requireComplete(boolean valid, String source) {
        if (!valid) {
            throw new ServiceUnavailableException(source + " did not return complete report data. Please try again later.");
        }
    }

    /** @return timestamp at the same precision as the saved database value */
    private static Instant generatedAt() {
        return Instant.now().truncatedTo(ChronoUnit.MICROS);
    }
}
