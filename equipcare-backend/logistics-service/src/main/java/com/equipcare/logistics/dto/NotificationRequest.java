package com.equipcare.logistics.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

/**
 * Body sent to org-service: POST /api/org/notifications.
 * targetHospitalId = null means all hospitals; targetUserId = only that user (used for renters).
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationRequest {

    private List<String> targetRoles;
    private String targetHospitalId;
    private String targetUserId;
    /** INFO, WARNING or URGENT. */
    private String severity;
    private String title;
    private String message;
    private String linkPath;
    private String referenceId;
}
