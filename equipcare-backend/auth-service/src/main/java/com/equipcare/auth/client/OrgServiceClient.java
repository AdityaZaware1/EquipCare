package com.equipcare.auth.client;

import com.equipcare.auth.config.FeignConfig;
import com.equipcare.auth.dto.AuditLogRequest;
import com.equipcare.auth.dto.HospitalSummary;
import com.equipcare.auth.dto.RoleSummary;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * Calls org-service over HTTP, written like a normal Java interface (OpenFeign makes the HTTP calls).
 * The address is looked up in Eureka by the service name (Phase 8).
 * The caller's login token is forwarded automatically (see FeignConfig).
 */
@FeignClient(name = "org-service", configuration = FeignConfig.class)
public interface OrgServiceClient {

    @GetMapping("/api/org/roles/{roleId}")
    RoleSummary getRole(@PathVariable("roleId") String roleId);

    @GetMapping("/api/org/hospitals/{hospitalId}")
    HospitalSummary getHospital(@PathVariable("hospitalId") String hospitalId);

    @PostMapping("/api/org/audit-logs")
    void createAuditLog(@RequestBody AuditLogRequest auditLogRequest);
}
