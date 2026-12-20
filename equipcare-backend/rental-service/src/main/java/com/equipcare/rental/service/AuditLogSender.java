package com.equipcare.rental.service;

import com.equipcare.rental.client.OrgServiceClient;
import com.equipcare.rental.dto.AuditLogRequest;
import com.equipcare.rental.enums.AuditAction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Sends an audit log entry ("who did what") to org-service.
 *
 * IMPORTANT: an audit log must never break the real action.
 * If org-service is down, we only write a warning in our log and continue.
 */
@Service
public class AuditLogSender {

    private static final Logger LOGGER = LoggerFactory.getLogger(AuditLogSender.class);

    private final OrgServiceClient orgServiceClient;
    private final String serviceName;

    public AuditLogSender(OrgServiceClient orgServiceClient,
                          @Value("${spring.application.name}") String serviceName) {
        this.orgServiceClient = orgServiceClient;
        this.serviceName = serviceName;
    }

    /** Records an action, for example RENTAL_REQUESTED on rental_request RR-000003. */
    public void sendAudit(AuditAction action, String entityType, String entityId, String summary) {
        AuditLogRequest auditLogRequest = AuditLogRequest.builder()
                .action(action.name())
                .entityType(entityType)
                .entityId(entityId)
                .summary(summary)
                .sourceService(serviceName)
                .build();

        try {
            orgServiceClient.createAuditLog(auditLogRequest);
        } catch (RuntimeException exception) {
            LOGGER.warn("Could not write audit log {} for {}: {}", action, entityId, exception.getMessage());
        }
    }
}
