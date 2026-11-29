package com.fintech.orgwise.expense;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Entry point of the Expense Approval Workflow service. */
@SpringBootApplication(scanBasePackages = {"com.fintech.orgwise.expense", "com.fintech.orgwise.common"})
public class ExpenseServiceApplication {

    /**
     * Starts the service.
     *
     * @param args command-line arguments
     */
    public static void main(String[] args) {
        SpringApplication.run(ExpenseServiceApplication.class, args);
    }
}
