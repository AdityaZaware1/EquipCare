package com.equipcare.logistics.client;

import com.equipcare.logistics.config.FeignConfig;
import com.equipcare.logistics.dto.RentalCallbackRequest;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * Tells rental-service what happened to a delivery ("callbacks"). Address: looked up in Eureka by the service name (Phase 8).
 * The logistics user's token is forwarded (rental-service allows role LOGISTICS on these endpoints).
 * Always used through RentalGateway, which turns failures into clear errors.
 */
@FeignClient(name = "rental-service", configuration = FeignConfig.class)
public interface RentalServiceClient {

    /** A driver was assigned. returnId is set for a return pickup, null for a rental delivery. */
    @PostMapping("/api/rental/internal/rentals/{rentalId}/dispatched")
    void rentalDispatched(@PathVariable("rentalId") String rentalId, @RequestBody RentalCallbackRequest request);

    /** The renter gave the right OTP: the rental starts. */
    @PostMapping("/api/rental/internal/rentals/{rentalId}/delivered")
    void rentalDelivered(@PathVariable("rentalId") String rentalId, @RequestBody RentalCallbackRequest request);

    /** The hospital gave the right OTP: the returned device is back at the hospital. */
    @PostMapping("/api/rental/internal/returns/{returnId}/arrived")
    void returnArrived(@PathVariable("returnId") String returnId, @RequestBody RentalCallbackRequest request);
}
