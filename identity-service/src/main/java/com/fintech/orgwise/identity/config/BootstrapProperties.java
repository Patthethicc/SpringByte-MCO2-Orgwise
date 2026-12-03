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

    /**
     * Tells whether the admin bootstrap should run at start-up.
     *
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @return whether the bootstrap runner should run
     */
    public boolean isEnabled() {
        return enabled;
    }

    /**
     * Turns the admin bootstrap on or off; called by Spring when binding configuration.
     *
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> isEnabled() returns the given value.</p>
     *
     * @param enabled whether the bootstrap runner should run
     */
    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    /**
     * Returns the username for the bootstrap admin.
     *
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @return username of the bootstrap admin
     */
    public String getUsername() {
        return username;
    }

    /**
     * Sets the username for the bootstrap admin.
     *
     * <p><b>Precondition:</b> username is a valid login name.</p>
     * <p><b>Postcondition:</b> getUsername() returns the given value.</p>
     *
     * @param username username of the bootstrap admin
     */
    public void setUsername(String username) {
        this.username = username;
    }

    /**
     * Returns the raw bootstrap password, which is BCrypt-encoded before it is saved.
     *
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @return raw password of the bootstrap admin, encoded before saving
     */
    public String getPassword() {
        return password;
    }

    /**
     * Sets the raw bootstrap password.
     *
     * <p><b>Precondition:</b> None; a blank password makes the bootstrap skip creating the
     * admin.</p>
     * <p><b>Postcondition:</b> getPassword() returns the given value.</p>
     *
     * @param password raw password of the bootstrap admin
     */
    public void setPassword(String password) {
        this.password = password;
    }

    /**
     * Returns the display name for the bootstrap admin.
     *
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @return display name of the bootstrap admin
     */
    public String getFullName() {
        return fullName;
    }

    /**
     * Sets the display name for the bootstrap admin.
     *
     * <p><b>Precondition:</b> fullName is non-blank.</p>
     * <p><b>Postcondition:</b> getFullName() returns the given value.</p>
     *
     * @param fullName display name of the bootstrap admin
     */
    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    /**
     * Returns the email for the bootstrap admin.
     *
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @return email of the bootstrap admin
     */
    public String getEmail() {
        return email;
    }

    /**
     * Sets the email for the bootstrap admin.
     *
     * <p><b>Precondition:</b> email is a valid, unused address.</p>
     * <p><b>Postcondition:</b> getEmail() returns the given value.</p>
     *
     * @param email email of the bootstrap admin
     */
    public void setEmail(String email) {
        this.email = email;
    }
}
