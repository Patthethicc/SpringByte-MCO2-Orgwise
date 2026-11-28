package com.fintech.orgwise.event.service;

import com.fintech.orgwise.event.client.ExpenseClient;
import com.fintech.orgwise.event.dto.EventDTO;
import com.fintech.orgwise.event.entity.Event;
import com.fintech.orgwise.event.exception.BusinessRuleException;
import com.fintech.orgwise.event.exception.ResourceNotFoundException;
import com.fintech.orgwise.event.repository.EventRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Unit tests for Event Service lifecycle invariants. */
@ExtendWith(MockitoExtension.class)
class EventServiceTest {

    @Mock
    EventRepository repository;

    @Mock
    ExpenseClient expenses;

    @InjectMocks
    EventService service;

    private EventDTO dto(BigDecimal budget) {
        return new EventDTO(
            null,
            "Spring Gala",
            "Annual fundraiser",
            "Main Hall",
            LocalDate.of(2026, 12, 1),
            budget
        );
    }

    @Test
    void createStoresValidEvent() {
        when(repository.save(any(Event.class))).thenAnswer(i -> i.getArgument(0));

        assertEquals("Spring Gala", service.create(dto(new BigDecimal("20000"))).name());
        verify(repository).save(any(Event.class));
    }

    @Test
    void lowerBudgetBelowReservedIsRejected() {
        Event event = new Event(
            "Spring Gala",
            "Annual fundraiser",
            "Main Hall",
            LocalDate.now(),
            new BigDecimal("20000")
        );
        when(repository.findById(1L)).thenReturn(Optional.of(event));
        when(expenses.getReservedAmount(1L)).thenReturn(new BigDecimal("15000"));

        assertThrows(
            BusinessRuleException.class,
            () -> service.update(1L, dto(new BigDecimal("10000")))
        );
        verify(repository, never()).save(any());
    }

    @Test
    void updateAllowedWhenBudgetCoversReservations() {
        Event event = new Event(
            "Spring Gala",
            null,
            "Main Hall",
            LocalDate.now(),
            new BigDecimal("20000")
        );
        when(repository.findById(1L)).thenReturn(Optional.of(event));
        when(expenses.getReservedAmount(1L)).thenReturn(new BigDecimal("15000"));
        when(repository.save(any(Event.class))).thenAnswer(i -> i.getArgument(0));

        assertEquals(
            new BigDecimal("16000"),
            service.update(1L, dto(new BigDecimal("16000"))).plannedBudget()
        );
    }

    @Test
    void deletionChecksForExpenseRequests() {
        Event event = new Event(
            "Spring Gala",
            null,
            "Main Hall",
            LocalDate.now(),
            new BigDecimal("20000")
        );
        when(repository.findById(1L)).thenReturn(Optional.of(event));
        when(expenses.hasExpenses(1L)).thenReturn(true);

        assertThrows(BusinessRuleException.class, () -> service.delete(1L));
        verify(repository, never()).delete(any(Event.class));
    }

    @Test
    void deletionAllowedOnlyWhenNoRequests() {
        Event event = new Event(
            "Spring Gala",
            null,
            "Main Hall",
            LocalDate.now(),
            new BigDecimal("20000")
        );
        when(repository.findById(1L)).thenReturn(Optional.of(event));
        when(expenses.hasExpenses(1L)).thenReturn(false);

        service.delete(1L);

        verify(repository).delete(event);
    }

    @Test
    void unknownEventIsNotFound() {
        when(repository.findById(4L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.get(4L));
    }
}