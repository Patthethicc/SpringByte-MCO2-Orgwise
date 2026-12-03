package com.fintech.orgwise.event;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Event and planned-budget bounded context application. */
@SpringBootApplication
public class EventServiceApplication {
    /**
     * Starts the service.
     *
     * <p><b>Precondition:</b> MySQL schema orgwise_event is reachable with the event user;
     * jwt.secret is configured.</p>
     * <p><b>Postcondition:</b> event-service is listening and registered with Eureka.</p>
     *
     * @param args Spring Boot command-line arguments
     */
    public static void main(String[] args) { SpringApplication.run(EventServiceApplication.class, args); }
}
