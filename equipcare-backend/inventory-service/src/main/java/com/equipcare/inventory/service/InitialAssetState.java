package com.equipcare.inventory.service;

import com.equipcare.inventory.enums.CalibrationStatus;
import com.equipcare.inventory.enums.InspectionStatus;
import com.equipcare.inventory.enums.MaintenanceStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * The starting check statuses and intervals that every unit of ONE registration batch gets
 * (the operational status is worked out later by AssetReadinessService).
 * Worked out once by AssetRegistrationService.decideInitialState(...).
 */
@Getter
@AllArgsConstructor
public class InitialAssetState {

    private final MaintenanceStatus maintenanceStatus;
    private final CalibrationStatus calibrationStatus;
    private final InspectionStatus inspectionStatus;
    /** Null when maintenance has no interval. */
    private final Integer maintenanceIntervalDays;
    /** Null when calibration has no interval. */
    private final Integer calibrationIntervalDays;
}
