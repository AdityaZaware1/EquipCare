package com.equipcare.auth.enums;

/** The actions auth-service writes into the audit trail (stored by org-service). */
public enum AuditAction {
    USER_CREATED,
    USER_UPDATED,
    USER_STATUS_CHANGED
}
