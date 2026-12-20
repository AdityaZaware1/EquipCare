package com.equipcare.inventory.enums;

/** What the asset is doing right now (the main status shown in tables). */
public enum OperationalStatus {
    AVAILABLE,
    RESERVED,
    IN_USE,
    IN_TRANSIT,
    MAINTENANCE,
    INSPECTION_PENDING,
    CALIBRATION_DUE,
    SANITIZATION_PENDING,
    QUARANTINED,
    RENTED,
    RETIRED,
    LOST
}
