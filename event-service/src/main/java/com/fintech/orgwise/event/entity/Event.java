package com.fintech.orgwise.event.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Event aggregate; {@code plannedBudget} is the spending cap owned by this context.
 */
@Entity
@Table(name = "events")
public class Event {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Size(max = 120)
    @Column(nullable = false, length = 120)
    private String name;

    @Size(max = 2000)
    @Column(length = 2000)
    private String description;

    @NotBlank
    @Size(max = 180)
    @Column(nullable = false, length = 180)
    private String location;

    @NotNull
    @Column(nullable = false)
    private LocalDate eventDate;

    @NotNull
    @DecimalMin(value = "0.0", inclusive = false)
    @Digits(integer = 12, fraction = 2)
    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal plannedBudget;

    protected Event() {
    }

    public Event(
        String name,
        String description,
        String location,
        LocalDate eventDate,
        BigDecimal plannedBudget
    ) {
        this.name = name;
        this.description = description;
        this.location = location;
        this.eventDate = eventDate;
        this.plannedBudget = plannedBudget;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public String getLocation() {
        return location;
    }

    public LocalDate getEventDate() {
        return eventDate;
    }

    public BigDecimal getPlannedBudget() {
        return plannedBudget;
    }

    public void update(
        String name,
        String description,
        String location,
        LocalDate eventDate,
        BigDecimal plannedBudget
    ) {
        this.name = name;
        this.description = description;
        this.location = location;
        this.eventDate = eventDate;
        this.plannedBudget = plannedBudget;
    }
}