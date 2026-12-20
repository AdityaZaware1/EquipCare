package com.equipcare.auth.service;

import com.equipcare.auth.client.OrgServiceClient;
import com.equipcare.auth.constants.AuthConstants;
import com.equipcare.auth.dto.AuditLogRequest;
import com.equipcare.auth.enums.AuditAction;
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

    /** Records an action done on a user (for example USER_CREATED for EMP-014). */
    public void sendUserAudit(AuditAction action, String userId, String summary) {
        AuditLogRequest auditLogRequest = AuditLogRequest.builder()
                .action(action.name())
                .entityType(AuthConstants.AUDIT_ENTITY_USER)
                .entityId(userId)
                .summary(summary)
                .sourceService(serviceName)
                .build();

        try {
            orgServiceClient.createAuditLog(auditLogRequest);
        } catch (RuntimeException exception) {
            LOGGER.warn("Could not write audit log {} for {}: {}", action, userId, exception.getMessage());
        }
    }
}
