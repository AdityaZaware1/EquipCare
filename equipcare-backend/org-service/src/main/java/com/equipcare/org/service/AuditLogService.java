package com.equipcare.org.service;

import com.equipcare.common.security.AuthenticatedUser;
import com.equipcare.common.security.CurrentUserHelper;
import com.equipcare.org.constants.OrgConstants;
import com.equipcare.org.dto.AuditLogRequest;
import com.equipcare.org.dto.AuditLogResponse;
import com.equipcare.org.entity.AuditLog;
import com.equipcare.org.enums.AuditAction;
import com.equipcare.org.mapper.AuditLogMapper;
import com.equipcare.org.repository.AuditLogRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * The audit trail: saves "who did what" and lists it for the Group Admin.
 * The actor (who) always comes from the JWT of the current request.
 */
@Service
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;
    private final Clock clock;
    private final String serviceName;

    public AuditLogService(AuditLogRepository auditLogRepository,
                           Clock clock,
                           @Value("${spring.application.name}") String serviceName) {
        this.auditLogRepository = auditLogRepository;
        this.clock = clock;
        this.serviceName = serviceName;
    }

    /** Used by org-service itself (hospital/role/settings changes). Runs in the caller's transaction. */
    @Transactional
    public void recordOwnAction(AuditAction action, String entityType, String entityId, String summary) {
        saveAuditLog(action.name(), entityType, entityId, summary, serviceName);
    }

    /** Used by other services through POST /api/org/audit-logs. */
    @Transactional
    public AuditLogResponse createFromRequest(AuditLogRequest request) {
        AuditLog savedLog = saveAuditLog(request.getAction(), request.getEntityType(),
                request.getEntityId(), request.getSummary(), request.getSourceService());
        return AuditLogMapper.toAuditLogResponse(savedLog);
    }

    /** Newest first. Both filters are optional (null or empty = no filter). */
    @Transactional(readOnly = true)
    public List<AuditLogResponse> listAuditLogs(String action, String entityType) {
        boolean hasAction = action != null && !action.isBlank();
        boolean hasEntityType = entityType != null && !entityType.isBlank();

        List<AuditLog> auditLogs;
        if (hasAction && hasEntityType) {
            auditLogs = auditLogRepository.findByActionAndEntityTypeOrderByCreatedAtDescAuditIdDesc(action, entityType);
        } else if (hasAction) {
            auditLogs = auditLogRepository.findByActionOrderByCreatedAtDescAuditIdDesc(action);
        } else if (hasEntityType) {
            auditLogs = auditLogRepository.findByEntityTypeOrderByCreatedAtDescAuditIdDesc(entityType);
        } else {
            auditLogs = auditLogRepository.findAllByOrderByCreatedAtDescAuditIdDesc();
        }

        List<AuditLogResponse> responses = new ArrayList<>();
        for (AuditLog auditLog : auditLogs) {
            responses.add(AuditLogMapper.toAuditLogResponse(auditLog));
        }
        return responses;
    }

    private AuditLog saveAuditLog(String action, String entityType, String entityId,
                                  String summary, String sourceService) {
        AuthenticatedUser actor = CurrentUserHelper.getCurrentUser();

        AuditLog auditLog = new AuditLog();
        auditLog.setAuditId(String.format(OrgConstants.AUDIT_ID_FORMAT, auditLogRepository.getNextAuditNumber()));
        auditLog.setCreatedAt(LocalDateTime.now(clock));
        auditLog.setActorId(actor.getUserId());
        auditLog.setActorRole(actor.getRoleId());
        auditLog.setAction(action);
        auditLog.setEntityType(entityType);
        auditLog.setEntityId(entityId);
        auditLog.setSummary(summary);
        auditLog.setSourceService(sourceService);
        return auditLogRepository.save(auditLog);
    }
}
