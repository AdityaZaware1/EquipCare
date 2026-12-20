package com.equipcare.inventory.client;

import com.equipcare.inventory.config.FeignConfig;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

/**
 * Calls rental-service (Phase 6). The address is looked up in Eureka by the service name (Phase 8).
 * The caller's login token is forwarded automatically (see FeignConfig).
 */
@FeignClient(name = "rental-service", configuration = FeignConfig.class)
public interface RentalServiceClient {

    /** "This rental-pool asset is ready again": rental-service finishes a return that waited for the checks. */
    @PostMapping("/api/rental/internal/assets/{assetId}/ready")
    void notifyAssetReady(@PathVariable("assetId") String assetId);
}
