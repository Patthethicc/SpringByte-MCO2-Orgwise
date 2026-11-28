package com.fintech.orgwise.config;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.config.server.EnableConfigServer;

/**
 * Orgwise Config Server.
 *
 * <p>Runs the {@code native} profile in development: configuration is read from
 * {@code config-repo/} on disk (mounted read-only in Docker), so no Git repository is needed.
 * Every service imports it with {@code optional:configserver:...}, which keeps local runs
 * possible when the Config Server is not up yet.</p>
 */
@SpringBootApplication
@EnableConfigServer
public class ConfigServerApplication {

    /**
     * Starts the Config Server on port 8888 by default.
     *
     * @param args command-line arguments
     */
    public static void main(String[] args) {
        SpringApplication.run(ConfigServerApplication.class, args);
    }
}
