package com.equipcare.rental.client;

import com.equipcare.rental.config.FeignConfig;
import com.equipcare.rental.dto.PostReturnRequest;
import com.equipcare.rental.dto.PostReturnResult;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * Calls maintenance-service to open the post-return ticket and sanitization request.
 * Address: looked up in Eureka by the service name (Phase 8). The Hospital Manager's token is forwarded (see FeignConfig).
 */
@FeignClient(name = "maintenance-service", configuration = FeignConfig.class)
public interface MaintenanceServiceClient {

    @PostMapping("/api/maintenance/internal/post-return")
    PostReturnResult createPostReturnChecks(@RequestBody PostReturnRequest request);
}
