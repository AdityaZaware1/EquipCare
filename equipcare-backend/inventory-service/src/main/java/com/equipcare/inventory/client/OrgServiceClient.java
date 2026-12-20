package com.equipcare.inventory.client;

import com.equipcare.inventory.config.FeignConfig;
import com.equipcare.inventory.dto.AuditLogRequest;
import com.equipcare.inventory.dto.HospitalSummary;
import com.equipcare.inventory.dto.NotificationRequest;
import com.equipcare.inventory.dto.SettingsSummary;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;

/**
 * Calls org-service over HTTP, written like a normal Java interface (OpenFeign makes the HTTP calls).
 * The address is looked up in Eureka by the service name (Phase 8).
 * The caller's login token is forwarded automatically (see FeignConfig).
 */
@FeignClient(name = "org-service", configuration = FeignConfig.class)
public interface OrgServiceClient {

    @GetMapping("/api/org/hospitals")
    List<HospitalSummary> listHospitals();

    @GetMapping("/api/org/hospitals/{hospitalId}")
    HospitalSummary getHospital(@PathVariable("hospitalId") String hospitalId);

    @GetMapping("/api/org/settings")
    SettingsSummary getSettings();

    @PostMapping("/api/org/audit-logs")
    void createAuditLog(@RequestBody AuditLogRequest auditLogRequest);

    @PostMapping("/api/org/notifications")
    void createNotification(@RequestBody NotificationRequest notificationRequest);
}
