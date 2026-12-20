package com.equipcare.rental.client;

import com.equipcare.rental.config.FeignConfig;
import com.equipcare.rental.dto.AuditLogRequest;
import com.equipcare.rental.dto.HospitalDetails;
import com.equipcare.rental.dto.HospitalSummary;
import com.equipcare.rental.dto.NotificationRequest;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;

/**
 * Calls org-service for hospital names and addresses, audit logs and bell notifications. Address: looked up in Eureka by the service name (Phase 8).
 * The caller's login token is forwarded automatically (see FeignConfig).
 */
@FeignClient(name = "org-service", configuration = FeignConfig.class)
public interface OrgServiceClient {

    @GetMapping("/api/org/hospitals")
    List<HospitalSummary> listHospitals();

    /** One hospital with its address (pickup / drop address of a logistics job). */
    @GetMapping("/api/org/hospitals/{hospitalId}")
    HospitalDetails getHospital(@PathVariable("hospitalId") String hospitalId);

    @PostMapping("/api/org/audit-logs")
    void createAuditLog(@RequestBody AuditLogRequest auditLogRequest);

    @PostMapping("/api/org/notifications")
    void createNotification(@RequestBody NotificationRequest notificationRequest);
}
