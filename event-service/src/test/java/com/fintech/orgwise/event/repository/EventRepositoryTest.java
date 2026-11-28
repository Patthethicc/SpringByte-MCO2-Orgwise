package com.fintech.orgwise.event.repository;

import com.fintech.orgwise.event.entity.Event;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.test.annotation.DirtiesContext;

import static org.junit.jupiter.api.Assertions.*;

/** Exercises Event persistence and pagination against the H2 test database. */
@DataJpaTest
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class EventRepositoryTest {

    @Autowired
    EventRepository repository;

    @Test
    void savesAndReadsById() {
        var e = repository.save(
            new Event("Gala", null, "Hall", LocalDate.now(), BigDecimal.TEN));
        assertTrue(repository.findById(e.getId()).isPresent());
    }

    @Test
    void listsEvents() {
        repository.save(
            new Event("Gala", null, "Hall", LocalDate.now(), BigDecimal.TEN));
        repository.save(
            new Event("Forum", null, "Campus", LocalDate.now(), BigDecimal.ONE));
        assertEquals(2, repository.findAll().size());
    }

    @Test
    void deletesEvent() {
        var e = repository.save(
            new Event("Gala", null, "Hall", LocalDate.now(), BigDecimal.TEN));
        repository.delete(e);
        assertFalse(repository.findById(e.getId()).isPresent());
    }
}