package com.fintech.orgwise.expense;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Entry point of the Expense Approval Workflow service. */
@SpringBootApplication(scanBasePackages = {"com.fintech.orgwise.expense", "com.fintech.orgwise.common"})
public class ExpenseServiceApplication {

    /**
     * Starts the service.
     *
     * <p><b>Precondition:</b> MySQL schema orgwise_expense is reachable with the expense user;
     * jwt.secret is configured.</p>
     * <p><b>Postcondition:</b> expense-service is listening and registered with Eureka.</p>
     *
     * @param args command-line arguments
     */
    public static void main(String[] args) {
        SpringApplication.run(ExpenseServiceApplication.class, args);
    }
}
