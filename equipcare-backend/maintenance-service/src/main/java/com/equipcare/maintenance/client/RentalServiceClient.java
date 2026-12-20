package com.equipcare.maintenance.client;

import com.equipcare.maintenance.config.FeignConfig;
import com.equipcare.maintenance.dto.RentalSummary;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

/**
 * Calls rental-service (Phase 6). Address: looked up in Eureka by the service name (Phase 8). The renter's token is forwarded,
 * so rental-service answers with the renter's OWN rentals only.
 */
@FeignClient(name = "rental-service", configuration = FeignConfig.class)
public interface RentalServiceClient {

    @GetMapping("/api/rental/rentals")
    List<RentalSummary> listRentals(@RequestParam("status") String status);
}
