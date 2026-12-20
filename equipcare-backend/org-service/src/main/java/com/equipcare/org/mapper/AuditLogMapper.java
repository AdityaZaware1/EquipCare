package com.equipcare.org.mapper;

import com.equipcare.org.dto.AuditLogResponse;
import com.equipcare.org.entity.AuditLog;

/** Converts an AuditLog entity into the JSON object sent to React. */
public final class AuditLogMapper {

    private AuditLogMapper() {
    }

    public static AuditLogResponse toAuditLogResponse(AuditLog auditLog) {
        return AuditLogResponse.builder()
                .auditId(auditLog.getAuditId())
                .createdAt(auditLog.getCreatedAt())
                .actorId(auditLog.getActorId())
                .actorRole(auditLog.getActorRole())
                .action(auditLog.getAction())
                .entityType(auditLog.getEntityType())
                .entityId(auditLog.getEntityId())
                .summary(auditLog.getSummary())
                .sourceService(auditLog.getSourceService())
                .build();
    }
}
