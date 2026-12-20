package com.equipcare.maintenance.service;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.maintenance.client.OrgServiceClient;
import com.equipcare.maintenance.dto.NotificationRequest;
import com.equipcare.maintenance.enums.AlertSeverity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Sends a bell notification to org-service.
 *
 * Like the audit log, a notification must never break the real action:
 * if org-service is down we only log a warning.
 */
@Service
public class NotificationSender {

    private static final Logger LOGGER = LoggerFactory.getLogger(NotificationSender.class);

    private final OrgServiceClient orgServiceClient;

    public NotificationSender(OrgServiceClient orgServiceClient) {
        this.orgServiceClient = orgServiceClient;
    }

    /**
     * Sends a notification to the given roles (of every hospital).
     *
     * Why no target hospital? org-service shows a hospital-targeted notification only to users
     * of THAT hospital, and the central teams (inventory, logistics, maintenance, sanitization) have no hospital.
     * So the hospital is written in the message text instead.
     */
    public void sendToRoles(List<String> targetRoles,
                            AlertSeverity severity,
                            String title,
                            String message,
                            String linkPath,
                            String referenceId) {
        NotificationRequest notificationRequest = NotificationRequest.builder()
                .targetRoles(targetRoles)
                .severity(severity.name())
                .title(title)
                .message(message)
                .linkPath(linkPath)
                .referenceId(referenceId)
                .build();
        send(notificationRequest);
    }

    /** Sends a notification only to the Hospital Manager(s) of one hospital. */
    public void sendToHospitalManager(String hospitalId,
                                      AlertSeverity severity,
                                      String title,
                                      String message,
                                      String linkPath,
                                      String referenceId) {
        NotificationRequest notificationRequest = NotificationRequest.builder()
                .targetRoles(List.of(RoleConstants.HOSPITAL_MANAGER))
                .targetHospitalId(hospitalId)
                .severity(severity.name())
                .title(title)
                .message(message)
                .linkPath(linkPath)
                .referenceId(referenceId)
                .build();
        send(notificationRequest);
    }

    private void send(NotificationRequest notificationRequest) {
        try {
            orgServiceClient.createNotification(notificationRequest);
        } catch (RuntimeException exception) {
            LOGGER.warn("Could not send notification '{}': {}", notificationRequest.getTitle(), exception.getMessage());
        }
    }
}
