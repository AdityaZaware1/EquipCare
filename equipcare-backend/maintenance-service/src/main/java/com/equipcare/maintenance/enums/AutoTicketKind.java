package com.equipcare.maintenance.enums;

/**
 * Phase 7: what kind of automatic ticket the ASSET_SCHEDULE_CHECK job asks for.
 * PREVENTIVE_MAINTENANCE = planned service (MaintenanceType.PREVENTIVE).
 * CALIBRATION = the calibration has expired; the ticket tells the technician to recalibrate.
 */
public enum AutoTicketKind {
    PREVENTIVE_MAINTENANCE,
    CALIBRATION
}
