package com.equipcare.org.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** One audit trail row as React sees it. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuditLogResponse {

    private String auditId;
    private LocalDateTime createdAt;
    private String actorId;
    private String actorRole;
    private String action;
    private String entityType;
    private String entityId;
    private String summary;
    private String sourceService;
}
