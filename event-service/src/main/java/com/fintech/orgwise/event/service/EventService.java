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

    public EventService(EventRepository repository, ExpenseClient expenseClient) {
        this.repository = repository;
        this.expenseClient = expenseClient;
    }

    @Transactional(readOnly = true)
    public Page<EventDTO> list(Pageable pageable) {
        return repository.findAll(pageable).map(EventDTO::from);
    }

    @Transactional(readOnly = true)
    public EventDTO get(Long id) {
        return EventDTO.from(require(id));
    }

    @Transactional(readOnly = true)
    public EventBudgetDTO getBudget(Long id) {
        Event event = require(id);
        return new EventBudgetDTO(event.getId(), event.getPlannedBudget());
    }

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

    @Transactional
    public void delete(Long id) {
        Event event = require(id);
        Boolean exists = expenseClient.hasExpenses(id);
        if (!Boolean.FALSE.equals(exists)) {
            throw new BusinessRuleException("An event with expense requests cannot be deleted.");
        }
        repository.delete(event);
    }

    private Event require(Long id) {
        return repository
            .findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Event " + id + " was not found."));
    }
}