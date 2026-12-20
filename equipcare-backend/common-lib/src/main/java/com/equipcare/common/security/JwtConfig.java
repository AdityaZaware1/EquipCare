package com.equipcare.common.security;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Creates ONE shared JwtService object for the whole service,
 * using the values from application.yml (app.jwt.*).
 * Phase 7: also the SystemTokenProvider for background jobs (app.system-token.*).
 *
 * Every service that scans "com.equipcare.common" gets this automatically.
 */
@Configuration
@EnableConfigurationProperties({JwtProperties.class, SystemTokenProperties.class})
public class JwtConfig {

    @Bean
    public JwtService jwtService(JwtProperties jwtProperties) {
        return new JwtService(jwtProperties.getSecret(), jwtProperties.getExpirationMinutes());
    }

    @Bean
    public SystemTokenProvider systemTokenProvider(JwtService jwtService, SystemTokenProperties systemTokenProperties) {
        return new SystemTokenProvider(jwtService, systemTokenProperties.getExpirationMinutes());
    }
}
