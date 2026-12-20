package com.equipcare.org;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;

/**
 * Starts org-service (port 8082): hospitals, roles, settings, audit logs, notifications.
 *
 * scanBasePackages: also scan "com.equipcare.common" so we get the shared
 * GlobalExceptionHandler, JwtService, SecurityErrorHandlers and Clock from common-lib.
 *
 * UserDetailsServiceAutoConfiguration is excluded because users log in through auth-service (JWT),
 * so Spring should not create its default "user" with a random password.
 */
@SpringBootApplication(
        scanBasePackages = {"com.equipcare.org", "com.equipcare.common"},
        exclude = UserDetailsServiceAutoConfiguration.class)
public class OrgServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(OrgServiceApplication.class, args);
    }
}
