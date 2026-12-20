package com.equipcare.maintenance.config;

import com.equipcare.common.constants.SecurityConstants;
import com.equipcare.common.security.JwtAuthenticationFilter;
import com.equipcare.common.security.JwtService;
import com.equipcare.common.security.SecurityErrorHandlers;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Security rules of maintenance-service.
 *
 * - No sessions/cookies ("stateless"): every request must carry its JWT.
 * - Only Swagger and the health check are open. Everything else needs a valid token.
 * - Role checks are written on the controller methods with @PreAuthorize (enabled by @EnableMethodSecurity).
 * - CORS is NOT configured here: only the api-gateway handles CORS.
 */
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   JwtService jwtService,
                                                   SecurityErrorHandlers securityErrorHandlers) throws Exception {
        http
                // CSRF protection is for cookie-based logins. We use a token header, so it is not needed.
                .csrf(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(rules -> rules
                        .requestMatchers(SecurityConstants.PUBLIC_PATHS).permitAll()
                        .anyRequest().authenticated())
                // Our JSON answers for 401 (not logged in) and 403 (wrong role)
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint(securityErrorHandlers)
                        .accessDeniedHandler(securityErrorHandlers))
                // Read the JWT before Spring's own login filter runs
                .addFilterBefore(new JwtAuthenticationFilter(jwtService), UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}
