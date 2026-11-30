package com.fintech.orgwise.identity.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * First-start bootstrap for the admin account. Values come from
 * {@code orgwise.identity.bootstrap.*} in the Config Server; the defaults keep local runs
 * working without it.
 */
@ConfigurationProperties(prefix = "orgwise.identity.bootstrap")
public class BootstrapProperties {

    private boolean enabled = true;
    private String username = "admin";
    private String password = "Admin@12345";
    private String fullName = "System Administrator";
    private String email = "admin@orgwise.local";

    /** @return whether the bootstrap runner should run */
    public boolean isEnabled() {
        return enabled;
    }

    /** @param enabled whether the bootstrap runner should run */
    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    /** @return username of the bootstrap admin */
    public String getUsername() {
        return username;
    }

    /** @param username username of the bootstrap admin */
    public void setUsername(String username) {
        this.username = username;
    }

    /** @return raw password of the bootstrap admin, encoded before saving */
    public String getPassword() {
        return password;
    }

    /** @param password raw password of the bootstrap admin */
    public void setPassword(String password) {
        this.password = password;
    }

    /** @return display name of the bootstrap admin */
    public String getFullName() {
        return fullName;
    }

    /** @param fullName display name of the bootstrap admin */
    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    /** @return email of the bootstrap admin */
    public String getEmail() {
        return email;
    }

    /** @param email email of the bootstrap admin */
    public void setEmail(String email) {
        this.email = email;
    }
}
