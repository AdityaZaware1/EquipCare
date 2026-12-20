package com.equipcare.maintenance.enums;

/** Result of a maintenance job (CLEARED = the asset may be used again). */
public enum MaintenanceOutcome {
    CLEARED,
    IN_PROGRESS,
    SCHEDULED,
    REQUIRED
}
