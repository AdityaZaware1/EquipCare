package com.equipcare.maintenance.enums;

/** Condition written on a maintenance certificate. NEEDS_REPAIR cannot be certified (see MaintenanceTicketService). */
public enum CertifiedCondition {
    EXCELLENT,
    GOOD,
    NEEDS_REPAIR
}
