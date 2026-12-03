package com.fintech.orgwise.event.service;

import com.fintech.orgwise.event.client.ExpenseClient;
import com.fintech.orgwise.event.dto.EventBudgetDTO;
import com.fintech.orgwise.event.dto.EventDTO;
import com.fintech.orgwise.event.entity.Event;
import com.fintech.orgwise.event.exception.BusinessRuleException;
import com.fintech.orgwise.event.exception.ResourceNotFoundException;
import com.fintech.orgwise.event.repository.EventRepository;
import java.math.BigDecimal;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Application rules for event lifecycle and planned-budget safeguards. */
@Service
public class EventService {

    private final EventRepository repository;
    private final ExpenseClient expenseClient;

    /**
     * Creates the service.
     *
     * <p><b>Precondition:</b> Both arguments are non-null.</p>
     * <p><b>Postcondition:</b> The service is ready to manage events.</p>
     *
     * @param repository event persistence
     * @param expenseClient Feign client for expense reservations
     */
    public EventService(EventRepository repository, ExpenseClient expenseClient) {
        this.repository = repository;
        this.expenseClient = expenseClient;
    }

    /**
     * Returns one page of events.
     *
     * <p><b>Precondition:</b> pageable is non-null.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @param pageable page request
     * @return the page of events
     */
    @Transactional(readOnly = true)
    public Page<EventDTO> list(Pageable pageable) {
        return repository.findAll(pageable).map(EventDTO::from);
    }

    /**
     * Returns one event.
     *
     * <p><b>Precondition:</b> id is non-null.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @param id event ID
     * @return the event
     * @throws ResourceNotFoundException if no event has that ID
     */
    @Transactional(readOnly = true)
    public EventDTO get(Long id) {
        return EventDTO.from(require(id));
    }

    /**
     * Returns the budget snapshot that expense-service uses to check reservations.
     *
     * <p><b>Precondition:</b> id is non-null.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @param id event ID
     * @return the event ID and planned budget
     * @throws ResourceNotFoundException if no event has that ID
     */
    @Transactional(readOnly = true)
    public EventBudgetDTO getBudget(Long id) {
        Event event = require(id);
        return new EventBudgetDTO(event.getId(), event.getPlannedBudget());
    }

    /**
     * Saves a new event.
     *
     * <p><b>Precondition:</b> input passed bean validation; the caller is a PRESIDENT or ADMIN.</p>
     * <p><b>Postcondition:</b> A new event with the given planned budget exists.</p>
     *
     * @param input validated event data; any ID is ignored
     * @return the saved event with its new ID
     */
    @Transactional
    public EventDTO create(EventDTO input) {
        Event event = new Event(
            input.name(),
            input.description(),
            input.location(),
            input.eventDate(),
            input.plannedBudget());
        return EventDTO.from(repository.save(event));
    }

    /**
     * Updates an event. Lowering the budget first asks expense-service how much is reserved and
     * refuses a budget below that amount.
     *
     * <p><b>Precondition:</b> input passed bean validation; the caller is a PRESIDENT or ADMIN.</p>
     * <p><b>Postcondition:</b> The event holds the new values and its budget still covers every
     * reservation; on any failure it is unchanged.</p>
     *
     * @param id event ID
     * @param input validated event data
     * @return the updated event
     * @throws ResourceNotFoundException if no event has that ID
     * @throws BusinessRuleException if the new budget is below current reservations
     * @throws ServiceUnavailableException if expense-service cannot confirm the reservations
     */
    @Transactional
    public EventDTO update(Long id, EventDTO input) {
        Event event = require(id);
        BigDecimal previous = event.getPlannedBudget();

        if (input.plannedBudget().compareTo(previous) < 0) {
            BigDecimal reserved = expenseClient.getReservedAmount(id);
            if (reserved == null || reserved.signum() < 0) {
                throw new IllegalStateException("Expense service returned an invalid reserved amount.");
            }
            if (input.plannedBudget().compareTo(reserved) < 0) {
                throw new BusinessRuleException(
                    "Planned budget cannot be lower than the amount reserved by expense requests (" + reserved + ").");
            }
        }

        event.update(
            input.name(),
            input.description(),
            input.location(),
            input.eventDate(),
            input.plannedBudget());
        return EventDTO.from(repository.save(event));
    }

    /**
     * Deletes an event after expense-service confirms no expense request references it.
     *
     * <p><b>Precondition:</b> The caller is a PRESIDENT or ADMIN.</p>
     * <p><b>Postcondition:</b> The event is deleted only when it has no expense requests; on any
     * failure it is unchanged.</p>
     *
     * @param id event ID
     * @throws ResourceNotFoundException if no event has that ID
     * @throws BusinessRuleException if expense requests reference the event
     * @throws ServiceUnavailableException if expense-service cannot confirm
     */
    @Transactional
    public void delete(Long id) {
        Event event = require(id);
        Boolean exists = expenseClient.hasExpenses(id);
        if (!Boolean.FALSE.equals(exists)) {
            throw new BusinessRuleException("An event with expense requests cannot be deleted.");
        }
        repository.delete(event);
    }

    /**
     * Loads an event or fails with 404.
     *
     * <p><b>Precondition:</b> id is non-null.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @param id event ID
     * @return the event
     * @throws ResourceNotFoundException if no event has that ID
     */
    private Event require(Long id) {
        return repository
            .findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Event " + id + " was not found."));
    }
}