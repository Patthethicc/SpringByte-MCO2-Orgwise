package com.fintech.orgwise.reporting.security;

import com.fintech.orgwise.common.security.CustomAccessDeniedHandler;
import com.fintech.orgwise.common.security.CustomAuthenticationEntryPoint;
import com.fintech.orgwise.common.security.JwtFilter;
import com.fintech.orgwise.common.security.Roles;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/** Applies one organization-wide role policy to both fresh and saved reports. */
@Configuration
public class SecurityConfig {

    /**
     * Authorizes both report reads before the controller can contact a source or read a snapshot.
     *
     * <p><b>Precondition:</b> All arguments are non-null.</p>
     * <p><b>Postcondition:</b> GET /api/v1/reports/** needs ADMIN, PRESIDENT or FINANCE_HEAD;
     * health and API docs are public; everything else is denied.</p>
     *
     * @param http Spring Security builder
     * @param jwtFilter common filter for the caller's bearer token
     * @param entryPoint standard JSON response for unauthenticated requests
     * @param accessDeniedHandler standard JSON response for forbidden requests
     * @return stateless filter chain for reporting endpoints
     * @throws Exception if the filter chain cannot be built
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, JwtFilter jwtFilter,
                                                   CustomAuthenticationEntryPoint entryPoint,
                                                   CustomAccessDeniedHandler accessDeniedHandler) throws Exception {
        return http.csrf(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(errors -> errors.authenticationEntryPoint(entryPoint)
                        .accessDeniedHandler(accessDeniedHandler))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/actuator/health/**", "/actuator/info", "/error",
                                "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/reports/**")
                        .hasAnyRole(Roles.ADMIN, Roles.PRESIDENT, Roles.FINANCE_HEAD)
                        .anyRequest().denyAll())
                .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class)
                .build();
    }

    /**
     * Keeps the common JWT filter inside Spring Security's filter chain.
     *
     * <p><b>Precondition:</b> jwtFilter is non-null.</p>
     * <p><b>Postcondition:</b> The filter runs only inside the security chain.</p>
     *
     * @param jwtFilter filter registered in the security chain
     * @return disabled standalone servlet registration
     */
    @Bean
    public FilterRegistrationBean<JwtFilter> jwtFilterRegistration(JwtFilter jwtFilter) {
        var registration = new FilterRegistrationBean<>(jwtFilter);
        registration.setEnabled(false);
        return registration;
    }

    /**
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> No form or basic login is possible.</p>
     *
     * @return empty user store for JWT-only access
     */
    @Bean
    public UserDetailsService noUsers() {
        return new InMemoryUserDetailsManager();
    }
}
