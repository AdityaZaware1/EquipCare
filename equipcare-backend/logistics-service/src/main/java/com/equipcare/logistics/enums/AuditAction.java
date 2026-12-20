package com.equipcare.logistics.enums;

/** The actions logistics-service writes into the audit trail (stored in org-service). */
public enum AuditAction {
    LOGISTICS_JOB_CREATED,
    LOGISTICS_JOB_ASSIGNED,
    DELIVERY_STAGE_UPDATED,
    DELIVERY_NOTES_UPDATED,
    DELIVERY_OTP_FAILED,
    DELIVERY_OTP_RESENT,
    DELIVERY_COMPLETED,
    PERSONNEL_CREATED,
    PERSONNEL_UPDATED,
    // Phase 7: support tickets
    SUPPORT_TICKET_RAISED,
    SUPPORT_TICKET_STARTED,
    SUPPORT_TICKET_RESOLVED
}
