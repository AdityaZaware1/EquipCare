package com.equipcare.inventory.enums;

/** Filter values of GET /api/inventory/readiness?filter= (empty = every asset that is not retired or lost). */
public enum ReadinessFilter {
    BLOCKED,
    MAINTENANCE_DUE,
    CALIBRATION_OVERDUE,
    CALIBRATION_DUE_SOON,
    INSPECTION_PENDING,
    QUARANTINED,
    SANITIZATION_PENDING,
    CLEARED
}
