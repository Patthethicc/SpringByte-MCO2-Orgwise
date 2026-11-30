package com.fintech.orgwise.event;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Event and planned-budget bounded context application. */
@SpringBootApplication
public class EventServiceApplication {
    /** Starts the service. */
    public static void main(String[] args) { SpringApplication.run(EventServiceApplication.class, args); }
}
