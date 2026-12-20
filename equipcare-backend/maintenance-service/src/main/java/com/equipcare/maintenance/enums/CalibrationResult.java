package com.equipcare.maintenance.enums;

/** Result of a calibration (VALID and DUE_SOON need a certificate number). */
public enum CalibrationResult {
    VALID,
    DUE_SOON,
    EXPIRED,
    PENDING
}
