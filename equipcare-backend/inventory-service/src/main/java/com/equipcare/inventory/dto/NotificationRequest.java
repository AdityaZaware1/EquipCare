package com.equipcare.inventory.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

/**
 * Body sent to org-service: POST /api/org/notifications.
 * An empty target means "everyone" for that part (for example targetHospitalId = null = all hospitals).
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
