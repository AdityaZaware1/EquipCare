package com.equipcare.logistics.service;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.logistics.client.OrgServiceClient;
import com.equipcare.logistics.dto.NotificationRequest;
import com.equipcare.logistics.enums.AlertSeverity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Sends a bell notification to org-service.
 *
 * Like the audit log, a notification must never break the real action:
 * if org-service is down we only log a warning.
 *
 * How org-service decides who sees a notification: role must match, AND the target hospital must be empty or
 * the user's hospital, AND the target user must be empty or the user. So:
 *   - Hospital Manager: role + targetHospitalId.
 *   - central teams (logistics, inventory): role only, never a hospital (they have none).
 *   - renter: role + targetUserId, never a hospital (renters have none).
 */
@Service
public class NotificationSender {

    private static final Logger LOGGER = LoggerFactory.getLogger(NotificationSender.class);

    private final OrgServiceClient orgServiceClient;

    public NotificationSender(OrgServiceClient orgServiceClient) {
        this.orgServiceClient = orgServiceClient;
    }

    /** Only the Hospital Manager(s) of one hospital. */
    public void sendToHospitalManager(String hospitalId, AlertSeverity severity, String title, String message,
                                      String linkPath, String referenceId) {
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

    /** Only one renter. */
    public void sendToRenter(String renterId, AlertSeverity severity, String title, String message,
                             String linkPath, String referenceId) {
        NotificationRequest notificationRequest = NotificationRequest.builder()
                .targetRoles(List.of(RoleConstants.EXTERNAL_RENTER))
                .targetUserId(renterId)
                .severity(severity.name())
                .title(title)
                .message(message)
                .linkPath(linkPath)
                .referenceId(referenceId)
                .build();
        send(notificationRequest);
    }

    /** Everyone with one of the roles (central teams: no hospital). */
    public void sendToRoles(List<String> targetRoles, AlertSeverity severity, String title, String message,
                            String linkPath, String referenceId) {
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

    private void send(NotificationRequest notificationRequest) {
        try {
            orgServiceClient.createNotification(notificationRequest);
        } catch (RuntimeException exception) {
            LOGGER.warn("Could not send notification '{}': {}", notificationRequest.getTitle(), exception.getMessage());
        }
    }
}
