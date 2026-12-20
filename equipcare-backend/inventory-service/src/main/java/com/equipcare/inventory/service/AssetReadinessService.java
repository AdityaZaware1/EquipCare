package com.equipcare.inventory.service;

import com.equipcare.inventory.entity.EquipmentAsset;
import com.equipcare.inventory.enums.InspectionStatus;
import com.equipcare.inventory.enums.MaintenanceStatus;
import com.equipcare.inventory.enums.OperationalStatus;
import com.equipcare.inventory.enums.SanitizationStatus;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * THE one place for the rule "which operational status follows from the asset's checks?"
 * (port of the status block at the end of recordMaintenanceOutcome / recordSanitizationOutcome in shared/core.js).
 *
 * Every piece of code that finishes a check, registers an asset or puts an asset back on the shelf
 * calls recomputeOperationalStatus(asset), so the rule is written only once.
 */
@Service
public class AssetReadinessService {

    /**
     * While an asset has one of these statuses it is busy or gone: a finished check must not
     * change the status (for example an IN_USE ventilator stays IN_USE after its calibration).
     */
    private static final List<OperationalStatus> STATUSES_NOT_RECOMPUTED = List.of(
            OperationalStatus.RESERVED,
            OperationalStatus.IN_TRANSIT,
            OperationalStatus.IN_USE,
            OperationalStatus.RENTED,
            OperationalStatus.RETIRED,
            OperationalStatus.LOST
    );

    private final AssetReadinessRules readinessRules;

    public AssetReadinessService(AssetReadinessRules readinessRules) {
        this.readinessRules = readinessRules;
    }

    /**
     * Sets the asset's operational status from its checks and returns it. The asset is NOT saved here.
     *
     * Priority (the first matching line wins):
     *   1. inspection FAILED                         -> QUARANTINED
     *   2. inspection PENDING (if required)          -> INSPECTION_PENDING
     *   3. maintenance not CLEARED (if required)     -> MAINTENANCE
     *   4. calibration not valid (if required)       -> CALIBRATION_DUE (EXPIRED, PENDING or due date in the past)
     *   5. not certified clean                       -> SANITIZATION_PENDING
     *   6. otherwise                                 -> AVAILABLE
     */
    public OperationalStatus recomputeOperationalStatus(EquipmentAsset asset) {
        if (STATUSES_NOT_RECOMPUTED.contains(asset.getOperationalStatus())) {
            return asset.getOperationalStatus();
        }
        OperationalStatus newStatus = decideStatusFromChecks(asset);
        asset.setOperationalStatus(newStatus);
        return newStatus;
    }

    private OperationalStatus decideStatusFromChecks(EquipmentAsset asset) {
        // A failed inspection always quarantines, even on a device where inspection is optional.
        if (asset.getInspectionStatus() == InspectionStatus.FAILED) {
            return OperationalStatus.QUARANTINED;
        }
        if (asset.isInspectionRequired() && asset.getInspectionStatus() == InspectionStatus.PENDING) {
            return OperationalStatus.INSPECTION_PENDING;
        }
        if (asset.isMaintenanceRequired() && asset.getMaintenanceStatus() != MaintenanceStatus.CLEARED) {
            return OperationalStatus.MAINTENANCE;
        }
        if (asset.isCalibrationRequired() && !readinessRules.isCalibrationOk(asset)) {
            return OperationalStatus.CALIBRATION_DUE;
        }
        if (asset.getSanitizationStatus() != SanitizationStatus.CERTIFIED_CLEAN) {
            return OperationalStatus.SANITIZATION_PENDING;
        }
        return OperationalStatus.AVAILABLE;
    }
}
