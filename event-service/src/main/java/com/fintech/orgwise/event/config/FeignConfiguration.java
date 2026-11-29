package com.fintech.orgwise.event.config;

import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Configuration;

/**
 * Keeps Feign initialization outside MVC and JPA test slices.
 */
@Configuration
@EnableFeignClients(basePackages = "com.fintech.orgwise.event.client")
public class FeignConfiguration {
}