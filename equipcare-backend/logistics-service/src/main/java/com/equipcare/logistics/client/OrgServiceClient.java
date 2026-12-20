package com.equipcare.logistics.client;

import com.equipcare.logistics.config.FeignConfig;
import com.equipcare.logistics.dto.AuditLogRequest;
import com.equipcare.logistics.dto.NotificationRequest;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * Calls org-service for audit logs and bell notifications (the OTP is sent to the receiver this way).
 * Address: looked up in Eureka by the service name (Phase 8). The caller's login token is forwarded automatically (see FeignConfig).
 */
@FeignClient(name = "org-service", configuration = FeignConfig.class)
public interface OrgServiceClient {

    @PostMapping("/api/org/audit-logs")
    void createAuditLog(@RequestBody AuditLogRequest auditLogRequest);

    @PostMapping("/api/org/notifications")
    void createNotification(@RequestBody NotificationRequest notificationRequest);
}
