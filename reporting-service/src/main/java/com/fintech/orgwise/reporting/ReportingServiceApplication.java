package com.fintech.orgwise.reporting;

import com.fintech.orgwise.common.client.FeignAuthInterceptor;
import com.fintech.orgwise.common.security.CustomAccessDeniedHandler;
import com.fintech.orgwise.common.security.CustomAuthenticationEntryPoint;
import com.fintech.orgwise.common.security.JwtFilter;
import com.fintech.orgwise.common.security.JwtUtil;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Import;

/** Runs the Reporting and Analytics service with its reporting database and upstream clients. */
@SpringBootApplication
@EnableFeignClients
@Import({JwtUtil.class, JwtFilter.class, CustomAuthenticationEntryPoint.class,
        CustomAccessDeniedHandler.class, FeignAuthInterceptor.class})
public class ReportingServiceApplication {

    /**
     * Starts the reporting application.
     *
     * <p><b>Precondition:</b> MySQL schema orgwise_reporting is reachable with the reporting user;
     * jwt.secret is configured.</p>
     * <p><b>Postcondition:</b> reporting-service is listening and registered with Eureka.</p>
     *
     * @param args Spring Boot command-line arguments
     */
    public static void main(String[] args) {
        SpringApplication.run(ReportingServiceApplication.class, args);
    }
}
