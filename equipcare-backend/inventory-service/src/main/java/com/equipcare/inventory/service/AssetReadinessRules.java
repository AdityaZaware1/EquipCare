package com.equipcare.inventory.service;

import com.equipcare.inventory.entity.EquipmentAsset;
import com.equipcare.inventory.enums.CalibrationStatus;
import com.equipcare.inventory.enums.InspectionStatus;
import com.equipcare.inventory.enums.MaintenanceStatus;
import com.equipcare.inventory.enums.OperationalStatus;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

/**
 * "Is this asset safe to use?" rules, ported from the prototype
 * (Engine.isMaintenanceBlocked and Engine.isCalibrationDueSoon in shared/core.js).
 *
 * Kept in one class because the asset list, the usage actions and the dashboard all need them.
 */
@Component
public class AssetReadinessRules {

    /** While an asset has one of these statuses it is waiting for a technician or cleaner. */
    private static final List<OperationalStatus> BLOCKING_STATUSES = List.of(
            OperationalStatus.MAINTENANCE,
            OperationalStatus.INSPECTION_PENDING,
            OperationalStatus.CALIBRATION_DUE,
            OperationalStatus.SANITIZATION_PENDING,
            OperationalStatus.QUARANTINED
    );

    private final Clock clock;

    public AssetReadinessRules(Clock clock) {
        this.clock = clock;
    }

    public LocalDate today() {
        return LocalDate.now(clock);
    }

    /**
     * True = the asset must not be used on a patient right now.
     * Blocked when its status is a "waiting for a check" status, or when a required
     * maintenance / calibration / inspection check is not OK.
     */
    public boolean isMaintenanceBlocked(EquipmentAsset asset) {
        if (BLOCKING_STATUSES.contains(asset.getOperationalStatus())) {
            return true;
        }
        if (asset.isMaintenanceRequired() && asset.getMaintenanceStatus() != MaintenanceStatus.CLEARED) {
            return true;
        }
        if (asset.isCalibrationRequired() && !isCalibrationOk(asset)) {
            return true;
        }
        return asset.isInspectionRequired() && asset.getInspectionStatus() != InspectionStatus.PASSED;
    }

    /** Calibration is required and has run out (status EXPIRED, or the due date is in the past). */
    public boolean isCalibrationExpired(EquipmentAsset asset) {
        if (!asset.isCalibrationRequired()) {
            return false;
        }
        if (asset.getCalibrationStatus() == CalibrationStatus.EXPIRED) {
            return true;
        }
        LocalDate nextCalibrationDate = asset.getNextCalibrationDate();
        return nextCalibrationDate != null && nextCalibrationDate.isBefore(today());
    }

    /** Calibration is still valid, but runs out within the next warningDays days. */
    public boolean isCalibrationDueSoon(EquipmentAsset asset, int warningDays) {
        if (!asset.isCalibrationRequired() || isCalibrationExpired(asset)) {
            return false;
        }
        if (asset.getCalibrationStatus() == CalibrationStatus.DUE_SOON) {
            return true;
        }
        LocalDate nextCalibrationDate = asset.getNextCalibrationDate();
        LocalDate warningLimit = today().plusDays(warningDays);
        return nextCalibrationDate != null && !nextCalibrationDate.isAfter(warningLimit);
    }

    /** VALID or DUE_SOON (still valid) and not past its date. PENDING / EXPIRED are not OK. */
    public boolean isCalibrationOk(EquipmentAsset asset) {
        if (isCalibrationExpired(asset)) {
            return false;
        }
        CalibrationStatus status = asset.getCalibrationStatus();
        return status == CalibrationStatus.VALID || status == CalibrationStatus.DUE_SOON;
    }
}
