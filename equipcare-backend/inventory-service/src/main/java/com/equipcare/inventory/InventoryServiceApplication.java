package com.equipcare.inventory;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * Starts inventory-service (port 8083).
 *
 * scanBasePackages: also scan "com.equipcare.common" so we get the shared
 * GlobalExceptionHandler, JwtService, SecurityErrorHandlers and Clock from common-lib.
 *
 * UserDetailsServiceAutoConfiguration is excluded because we use JWT login only,
 * so Spring should not create its default "user" with a random password.
 */
@SpringBootApplication(
        scanBasePackages = {"com.equipcare.inventory", "com.equipcare.common"},
        exclude = UserDetailsServiceAutoConfiguration.class)
@EnableFeignClients(basePackages = "com.equipcare.inventory.client")
public class InventoryServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(InventoryServiceApplication.class, args);
    }
}
