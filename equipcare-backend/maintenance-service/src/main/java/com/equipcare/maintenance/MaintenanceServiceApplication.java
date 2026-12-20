package com.equipcare.maintenance;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * Starts maintenance-service (port 8084): maintenance, calibration and inspection records,
 * maintenance tickets, sanitization requests and certificates.
 *
 * scanBasePackages: also scan "com.equipcare.common" for the shared GlobalExceptionHandler,
 * JwtService, SecurityErrorHandlers and Clock. UserDetailsServiceAutoConfiguration is excluded
 * because we use JWT login only.
 */
@SpringBootApplication(
        scanBasePackages = {"com.equipcare.maintenance", "com.equipcare.common"},
        exclude = UserDetailsServiceAutoConfiguration.class)
@EnableFeignClients(basePackages = "com.equipcare.maintenance.client")
public class MaintenanceServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(MaintenanceServiceApplication.class, args);
    }
}
