package com.equipcare.rental;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * Starts rental-service (port 8086): the rental catalog, renter carts, rental requests,
 * rentals (read-only in Phase 5) and the renter / hospital rental dashboards.
 *
 * scanBasePackages: also scan "com.equipcare.common" for the shared GlobalExceptionHandler,
 * JwtService, SecurityErrorHandlers and Clock. UserDetailsServiceAutoConfiguration is excluded
 * because we use JWT login only.
 */
@SpringBootApplication(
        scanBasePackages = {"com.equipcare.rental", "com.equipcare.common"},
        exclude = UserDetailsServiceAutoConfiguration.class)
@EnableFeignClients(basePackages = "com.equipcare.rental.client")
public class RentalServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(RentalServiceApplication.class, args);
    }
}
