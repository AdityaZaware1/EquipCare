package com.equipcare.maintenance.enums;

/** The actions maintenance-service writes into the audit trail (stored in org-service). */
public enum AuditAction {
    MAINTENANCE_RECORDED,
    CALIBRATION_RECORDED,
    INSPECTION_RECORDED,
    TICKET_RAISED,
    TICKET_ASSIGNED,
    TICKET_CERTIFIED,
    TICKET_FEEDBACK,
    SANITIZATION_REQUESTED,
    ASSET_SANITIZED
}
