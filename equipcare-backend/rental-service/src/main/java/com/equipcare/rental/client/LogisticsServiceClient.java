package com.equipcare.rental.client;

import com.equipcare.rental.config.FeignConfig;
import com.equipcare.rental.dto.LogisticsJobRequest;
import com.equipcare.rental.dto.LogisticsJobSummary;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * Calls logistics-service to create delivery and return pickup jobs. Address: looked up in Eureka by the service name (Phase 8).
 * The caller's login token is forwarded automatically (see FeignConfig).
 * Always used through LogisticsGateway, which turns failures into clear errors.
 */
@FeignClient(name = "logistics-service", configuration = FeignConfig.class)
public interface LogisticsServiceClient {

    @PostMapping("/api/logistics/jobs")
    LogisticsJobSummary createJob(@RequestBody LogisticsJobRequest request);
}
