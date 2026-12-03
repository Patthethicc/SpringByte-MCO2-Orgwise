package com.fintech.orgwise.identity.config;

import com.fintech.orgwise.identity.entity.Officer;
import com.fintech.orgwise.identity.entity.Role;
import com.fintech.orgwise.identity.repository.OfficerRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Creates the first admin on start-up when the officers table has no active admin.
 *
 * <p>Existing rows are never modified, so restarting does not reset a changed password. The
 * bootstrap is idempotent and can be disabled with
 * {@code orgwise.identity.bootstrap.enabled=false}.</p>
 */
@Configuration
@EnableConfigurationProperties(BootstrapProperties.class)
public class IdentityBootstrapConfiguration {

    private static final Logger log = LoggerFactory.getLogger(IdentityBootstrapConfiguration.class);

    /**
     * Registers the start-up runner that seeds the first admin.
     *
     * <p><b>Precondition:</b> All arguments are non-null.</p>
     * <p><b>Postcondition:</b> The returned runner calls bootstrap once the application has
     * started.</p>
     *
     * @param repository officer persistence
     * @param encoder    BCrypt encoder
     * @param properties bootstrap credentials
     * @return runner that seeds the admin if needed
     */
    @Bean
    public ApplicationRunner identityBootstrap(OfficerRepository repository, PasswordEncoder encoder,
                                               BootstrapProperties properties) {
        return args -> bootstrap(repository, encoder, properties);
    }

    /**
     * Seeds an admin when none exists.
     *
     * <p><b>Precondition:</b> All arguments are non-null and the officers table exists.</p>
     * <p><b>Postcondition:</b> If enabled, no active admin exists, the username is free and the
     * password is non-blank, exactly one active ADMIN is saved; otherwise nothing changes.</p>
     *
     * @param repository officer persistence
     * @param encoder    BCrypt encoder
     * @param properties bootstrap credentials
     * @return {@code true} if an admin was created
     */
    static boolean bootstrap(OfficerRepository repository, PasswordEncoder encoder, BootstrapProperties properties) {
        if (!properties.isEnabled()) {
            log.info("Identity bootstrap disabled");
            return false;
        }
        if (repository.countByRoleAndActiveTrue(Role.ADMIN) > 0) {
            log.info("An active admin already exists, identity bootstrap skipped");
            return false;
        }
        if (repository.existsByUsernameIgnoreCase(properties.getUsername())) {
            log.warn("Bootstrap username '{}' already exists but is not an active admin; leaving it untouched",
                    properties.getUsername());
            return false;
        }
        if (properties.getPassword() == null || properties.getPassword().isBlank()) {
            log.warn("Bootstrap password is blank; no admin was created");
            return false;
        }
        Officer admin = new Officer(properties.getUsername(), encoder.encode(properties.getPassword()),
                properties.getFullName(), properties.getEmail(), Role.ADMIN);
        repository.save(admin);
        log.info("Bootstrapped admin officer '{}'", properties.getUsername());
        return true;
    }
}
