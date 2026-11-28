package com.fintech.orgwise.event.repository;

import com.fintech.orgwise.event.entity.Event;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Persistence for the Event aggregate.
 */
public interface EventRepository extends JpaRepository<Event, Long> {
}
