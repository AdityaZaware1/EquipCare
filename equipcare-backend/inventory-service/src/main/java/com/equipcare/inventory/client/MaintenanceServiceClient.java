package com.equipcare.inventory.client;

import com.equipcare.inventory.config.FeignConfig;
import com.equipcare.inventory.dto.AutoTicketsRequest;
import com.equipcare.inventory.dto.AutoTicketsResult;
import com.equipcare.inventory.dto.InternalSanitizationRequest;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * Calls maintenance-service (Phase 4). The address is looked up in Eureka by the service name (Phase 8).
 * The caller's login token is forwarded automatically (see FeignConfig).
 */
@FeignClient(name = "maintenance-service", configuration = FeignConfig.class)
public interface MaintenanceServiceClient {

    /** Opens a POST_USE sanitization request after a Hospital Manager releases an asset for sanitization. */
    @PostMapping("/api/maintenance/sanitization/requests/internal")
    void createInternalSanitizationRequest(@RequestBody InternalSanitizationRequest request);

    /** Phase 7: automatic preventive-maintenance and calibration tickets (ASSET_SCHEDULE_CHECK job, system token). */
    @PostMapping("/api/maintenance/internal/auto-tickets")
    AutoTicketsResult createAutoTickets(@RequestBody AutoTicketsRequest request);
}
