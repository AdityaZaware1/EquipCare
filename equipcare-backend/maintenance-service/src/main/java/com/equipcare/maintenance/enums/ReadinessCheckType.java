package com.equipcare.maintenance.enums;

/** Which check we report to inventory-service (POST /api/inventory/assets/{id}/readiness). */
public enum ReadinessCheckType {
    MAINTENANCE,
    CALIBRATION,
    INSPECTION,
    SANITIZATION
}
