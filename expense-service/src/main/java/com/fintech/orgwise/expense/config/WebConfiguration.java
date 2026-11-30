package com.fintech.orgwise.expense.config;

import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Configuration;

/** Enables Feign here, not on the application class, so web and JPA test slices skip it. */
@Configuration
@EnableFeignClients(basePackages = "com.fintech.orgwise.expense.client")
public class WebConfiguration {
}
