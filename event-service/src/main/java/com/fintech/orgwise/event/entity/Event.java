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

    /**
     * Creates an empty event for JPA.
     *
     * <p><b>Precondition:</b> Called only by JPA when loading a row.</p>
     * <p><b>Postcondition:</b> An empty instance exists for JPA to populate.</p>
     */
    protected Event() {
    }

    /**
     * Creates a new event with its planned budget.
     *
     * <p><b>Precondition:</b> Values passed bean validation; plannedBudget is greater than
     * zero.</p>
     * <p><b>Postcondition:</b> An unsaved event holds the given values.</p>
     *
     * @param name event name
     * @param description optional description
     * @param location venue
     * @param eventDate date the event takes place
     * @param plannedBudget spending cap in PHP
     */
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

    /**
     * Returns the database identifier.
     *
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @return the ID, or null before the event is saved
     */
    public Long getId() {
        return id;
    }

    /**
     * Returns the event name.
     *
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @return the name
     */
    public String getName() {
        return name;
    }

    /**
     * Returns the event description.
     *
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @return the description, may be null
     */
    public String getDescription() {
        return description;
    }

    /**
     * Returns the venue.
     *
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @return the location
     */
    public String getLocation() {
        return location;
    }

    /**
     * Returns the date the event takes place.
     *
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @return the event date
     */
    public LocalDate getEventDate() {
        return eventDate;
    }

    /**
     * Returns the planned budget, the cap on the event's expense reservations.
     *
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @return the planned budget in PHP
     */
    public BigDecimal getPlannedBudget() {
        return plannedBudget;
    }

    /**
     * Replaces the event's details and planned budget.
     *
     * <p><b>Precondition:</b> EventService has checked that the new budget covers current
     * reservations.</p>
     * <p><b>Postcondition:</b> The event holds the new values; they are saved when the transaction
     * commits.</p>
     *
     * @param name event name
     * @param description optional description
     * @param location venue
     * @param eventDate date the event takes place
     * @param plannedBudget new spending cap in PHP
     */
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