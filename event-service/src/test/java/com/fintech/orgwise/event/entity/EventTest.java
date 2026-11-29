package com.fintech.orgwise.event.entity;

import static org.junit.jupiter.api.Assertions.assertTrue;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

/** Validates required event fields and positive planned budget constraints. */
class EventTest {

  private final Validator validator =
      Validation.buildDefaultValidatorFactory().getValidator();

  @Test
  void positiveBudgetEventIsValid() {
    Event event = new Event(
        "Gala", null, "Hall", LocalDate.now(), new BigDecimal("1.00"));

    assertTrue(validator.validate(event).isEmpty());
  }

  @Test
  void zeroBudgetIsInvalid() {
    Event event = new Event(
        "Gala", null, "Hall", LocalDate.now(), BigDecimal.ZERO);

    boolean hasBudgetViolation = validator.validate(event).stream()
        .anyMatch(v -> v.getPropertyPath().toString().equals("plannedBudget"));

    assertTrue(hasBudgetViolation);
  }

  @Test
  void blankRequiredNameIsInvalid() {
    Event event = new Event(
        " ", null, "Hall", LocalDate.now(), BigDecimal.ONE);

    boolean hasNameViolation = validator.validate(event).stream()
        .anyMatch(v -> v.getPropertyPath().toString().equals("name"));

    assertTrue(hasNameViolation);
  }
}