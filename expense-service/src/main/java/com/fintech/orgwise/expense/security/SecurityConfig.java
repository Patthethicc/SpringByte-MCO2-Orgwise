package com.fintech.orgwise.expense.security;

import com.fintech.orgwise.common.security.CustomAccessDeniedHandler;
import com.fintech.orgwise.common.security.CustomAuthenticationEntryPoint;
import com.fintech.orgwise.common.security.JwtFilter;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.*;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/** Stateless JWT security using orgwise-common; role rules live on the controllers. */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    /**
     * Builds the stateless security chain: health and API docs are public; every other request
     * needs a valid JWT.
     *
     * <p><b>Precondition:</b> All arguments are non-null.</p>
     * <p><b>Postcondition:</b> Unauthenticated calls get a JSON 401 and forbidden calls a JSON
     * 403.</p>
     *
     * @param http          security builder
     * @param jwtFilter     shared token filter
     * @param entryPoint    JSON 401 writer
     * @param deniedHandler JSON 403 writer
     * @return the filter chain
     * @throws Exception if the chain cannot be built
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, JwtFilter jwtFilter,
                                                   CustomAuthenticationEntryPoint entryPoint,
                                                   CustomAccessDeniedHandler deniedHandler) throws Exception {
        return http.csrf(c -> c.disable())
                .formLogin(f -> f.disable())
                .httpBasic(b -> b.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(a -> a
                        .requestMatchers("/actuator/health", "/actuator/health/**", "/actuator/info",
                                "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html", "/error").permitAll()
                        .anyRequest().authenticated())
                .exceptionHandling(e -> e.authenticationEntryPoint(entryPoint).accessDeniedHandler(deniedHandler))
                .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class)
                .build();
    }

    /**
     * Stops Spring Boot from also registering the JWT filter as a plain servlet filter.
     *
     * <p><b>Precondition:</b> jwtFilter is non-null.</p>
     * <p><b>Postcondition:</b> The filter runs only inside the security chain.</p>
     *
     * @param jwtFilter shared token filter
     * @return a disabled registration, so the filter runs only inside the security chain
     */
    @Bean
    public FilterRegistrationBean<JwtFilter> jwtFilterRegistration(JwtFilter jwtFilter) {
        FilterRegistrationBean<JwtFilter> registration = new FilterRegistrationBean<>(jwtFilter);
        registration.setEnabled(false);
        return registration;
    }

    /**
     * Provides an empty user store so Spring Boot does not create a default password user.
     *
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> No form or basic login is possible.</p>
     *
     * @return an empty user store, which stops Boot from creating a default password user
     */
    @Bean
    public UserDetailsService noUsers() {
        return new InMemoryUserDetailsManager();
    }
}
