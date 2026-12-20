package com.equipcare.org.controller;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.org.dto.AuditLogRequest;
import com.equipcare.org.dto.AuditLogResponse;
import com.equipcare.org.service.AuditLogService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Audit trail. Only the Group Admin can read it.
 * Any logged-in caller (usually another service) can add an entry.
 */
@RestController
@RequestMapping("/api/org/audit-logs")
public class AuditLogController {

    private final AuditLogService auditLogService;

    public AuditLogController(AuditLogService auditLogService) {
        this.auditLogService = auditLogService;
    }

    /** Newest first. Optional filters: ?action=HOSPITAL_CREATED and/or ?entityType=hospital */
    @GetMapping
    @PreAuthorize(RoleConstants.IS_GROUP_ADMIN)
    public List<AuditLogResponse> listAuditLogs(@RequestParam(required = false) String action,
                                                @RequestParam(required = false) String entityType) {
        return auditLogService.listAuditLogs(action, entityType);
    }

    @PostMapping
    @PreAuthorize(RoleConstants.IS_LOGGED_IN)
    @ResponseStatus(HttpStatus.CREATED)
    public AuditLogResponse createAuditLog(@Valid @RequestBody AuditLogRequest request) {
        return auditLogService.createFromRequest(request);
    }
}
