package com.equipcare.inventory.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Body sent to org-service: POST /api/org/audit-logs.
 * The actor (who did it) is NOT sent: org-service reads it from the forwarded JWT.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuditLogRequest {

    private String action;
    private String entityType;
    private String entityId;
    private String summary;
    private String sourceService;
}
