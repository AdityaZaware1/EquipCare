package com.equipcare.inventory.enums;

/** Which readiness check maintenance-service is reporting on (body of POST /assets/{id}/readiness). */
public enum ReadinessCheckType {
    MAINTENANCE,
    CALIBRATION,
    INSPECTION,
    SANITIZATION
}
