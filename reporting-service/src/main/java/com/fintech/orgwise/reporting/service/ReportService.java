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
     * <p><b>Precondition:</b> All arguments are non-null.</p>
     * <p><b>Postcondition:</b> The service is ready to build reports.</p>
     *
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
     * <p><b>Precondition:</b> The caller is authorized to read reports.</p>
     * <p><b>Postcondition:</b> Either a complete fresh summary was saved as a new snapshot, or no
     * snapshot was written and the latest saved summary is returned marked stale.</p>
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
     * <p><b>Precondition:</b> The caller is authorized to read reports.</p>
     * <p><b>Postcondition:</b> Either a complete fresh report was saved as a new snapshot for this
     * event, or no snapshot was written and the latest saved one is returned marked stale.</p>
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

    /**
     * Reads every page of event budgets and checks the set is complete.
     *
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> No state changes; the list has no duplicate IDs and matches the
     * reported total.</p>
     *
     * @return every page of valid event budgets ordered by event ID
     * @throws ServiceUnavailableException if any page is missing, inconsistent or invalid
     */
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
     * Reads one page of event budgets and checks it is not truncated.
     *
     * <p><b>Precondition:</b> page is zero or more.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @param page expected zero-based page index
     * @return one complete page of Event's budget data
     * @throws ServiceUnavailableException if the page does not match the reported totals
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
     * Reads one event's approved but unpaid amount from expense-service.
     *
     * <p><b>Precondition:</b> eventId is positive.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @param eventId positive event ID already verified with Event
     * @return approved but unpaid amount, or zero when this event has no approved expenses
     * @throws ServiceUnavailableException if expense-service is down or returns invalid totals
     */
    private BigDecimal eventReservation(long eventId) {
        EventExpenseAggregate aggregate = expenseClient.getEventAggregate(eventId);
        requireComplete(aggregate != null && aggregate.eventId() != null && aggregate.eventId() == eventId,
                "expense-service");
        return approvedUnpaid(aggregate.approved(), aggregate.disbursed());
    }

    /**
     * Computes approved minus disbursed.
     *
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> No state changes; the result is zero or more.</p>
     *
     * @param approved value including expenses already marked disbursed by Expense
     * @param disbursed amount already marked disbursed by Expense
     * @return approved unpaid commitments
     * @throws ServiceUnavailableException if either amount is missing or negative, or disbursed
     *     exceeds approved
     */
    private static BigDecimal approvedUnpaid(BigDecimal approved, BigDecimal disbursed) {
        requireComplete(hasAmount(approved) && hasAmount(disbursed)
                && approved.compareTo(disbursed) >= 0, "expense-service");
        return approved.subtract(disbursed);
    }

    /**
     * Reads and validates treasury totals.
     *
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @return validated organization amounts and rows from Treasury
     * @throws ServiceUnavailableException if treasury-service is down or returns invalid totals
     */
    private TreasuryAggregateDTO getTreasury() {
        TreasuryAggregateDTO treasury = treasuryClient.getAggregate();
        requireComplete(treasury != null && hasAmount(treasury.balance()) && hasAmount(treasury.totalDisbursed())
                && treasury.currency() != null && treasury.currency().matches("[A-Z]{3}"), "treasury-service");
        return treasury;
    }

    /**
     * Indexes completed disbursements by event.
     *
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @param rows Treasury's list of event-linked completed disbursements
     * @return completed amounts indexed by event ID
     * @throws ServiceUnavailableException if a row is invalid or an event appears twice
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
     * Unwraps event-service's response envelope.
     *
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @param response Event's public response envelope
     * @param <T> expected payload type
     * @return usable Event response body
     * @throws ServiceUnavailableException if the response is missing, unsuccessful or empty
     */
    private static <T> T eventBody(ApiResponseDTO<T> response) {
        requireComplete(response != null && response.success() && response.data() != null, "event-service");
        return response.data();
    }

    /**
     * Validates an event's identity, name and budget.
     *
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @param event event identity, name and budget to validate before joining its figures
     * @throws ServiceUnavailableException if any field is missing or invalid
     */
    private static void checkEvent(EventBudgetDTO event) {
        requireComplete(event != null && event.id() != null && event.id() > 0
                && event.name() != null && !event.name().isBlank() && hasAmount(event.plannedBudget()),
                "event-service");
    }

    /**
     * Checks that a monetary value is usable.
     *
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @param amount monetary value supplied by a source
     * @return true if the value is present and nonnegative
     */
    private static boolean hasAmount(BigDecimal amount) {
        return amount != null && amount.signum() >= 0;
    }

    /**
     * Fails the refresh when source data is incomplete, which triggers the snapshot fallback.
     *
     * <p><b>Precondition:</b> source is non-null.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @param valid whether the source provided a complete usable result
     * @param source name of the service supplying the result
     * @throws ServiceUnavailableException if any required report data is unavailable
     */
    private static void requireComplete(boolean valid, String source) {
        if (!valid) {
            throw new ServiceUnavailableException(source + " did not return complete report data. Please try again later.");
        }
    }

    /**
     * Returns the current time.
     *
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> No state changes; the value is truncated to microseconds to match
     * the stored column.</p>
     *
     * @return timestamp at the same precision as the saved database value
     */
    private static Instant generatedAt() {
        return Instant.now().truncatedTo(ChronoUnit.MICROS);
    }
}
