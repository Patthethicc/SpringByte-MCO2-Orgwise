package com.fintech.orgwise.identity.config;

import com.fintech.orgwise.common.security.CustomAccessDeniedHandler;
import com.fintech.orgwise.common.security.CustomAuthenticationEntryPoint;
import com.fintech.orgwise.common.security.JwtFilter;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Stateless JWT security for identity-service.
 *
 * <ul>
 *   <li>Login, registration, health and OpenAPI docs are public.</li>
 *   <li>Everything else, including {@code /api/v1/internal/**}, needs a valid JWT. The gateway
 *       blocks {@code /internal/**} from outside; inside the network callers forward the user's
 *       token or a service token.</li>
 *   <li>Admin rules are enforced with {@code @PreAuthorize} on the controller and again in the
 *       service layer, as in MCO1.</li>
 * </ul>
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    /**
     * Builds the stateless security chain: login, registration, health and API docs are public;
     * every other request needs a valid JWT.
     *
     * <p><b>Precondition:</b> All arguments are non-null.</p>
     * <p><b>Postcondition:</b> Requests pass through JwtFilter; unauthenticated calls get a JSON
     * 401 and forbidden calls a JSON 403.</p>
     *
     * @param http                security builder
     * @param jwtFilter           shared JWT validation filter
     * @param entryPoint          JSON 401 writer
     * @param accessDeniedHandler JSON 403 writer
     * @return the filter chain
     * @throws Exception if the chain cannot be built
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, JwtFilter jwtFilter,
                                                   CustomAuthenticationEntryPoint entryPoint,
                                                   CustomAccessDeniedHandler accessDeniedHandler) throws Exception {
        http.csrf(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(handling -> handling.authenticationEntryPoint(entryPoint)
                        .accessDeniedHandler(accessDeniedHandler))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/login", "/api/v1/auth/register").permitAll()
                        .requestMatchers("/actuator/health/**", "/actuator/health", "/actuator/info").permitAll()
                        .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                        .requestMatchers("/error").permitAll()
                        .anyRequest().authenticated())
                .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    /**
     * Stops Spring Boot from also registering the JWT filter as a plain servlet filter; it must
     * only run inside the security chain, after the security context has been set up.
     *
     * <p><b>Precondition:</b> jwtFilter is non-null.</p>
     * <p><b>Postcondition:</b> JwtFilter runs only inside the security chain, never as a separate
     * servlet filter.</p>
     *
     * @param jwtFilter the shared JWT filter bean
     * @return a disabled registration
     */
    @Bean
    public FilterRegistrationBean<JwtFilter> jwtFilterRegistration(JwtFilter jwtFilter) {
        FilterRegistrationBean<JwtFilter> registration = new FilterRegistrationBean<>(jwtFilter);
        registration.setEnabled(false);
        return registration;
    }

    /**
     * Provides the password encoder used for registration, admin creation and login.
     *
     * <p><b>Precondition:</b> None.</p>
     * <p><b>Postcondition:</b> Returns a new BCrypt encoder; no state changes.</p>
     *
     * @return BCrypt with the default strength, matching MCO1
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
