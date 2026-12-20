package com.equipcare.inventory.service;

import com.equipcare.common.exception.BusinessException;
import com.equipcare.inventory.dto.ReadinessUpdateRequest;
import com.equipcare.inventory.entity.EquipmentAsset;
import com.equipcare.inventory.enums.AssetCondition;
import com.equipcare.inventory.enums.CalibrationStatus;
import com.equipcare.inventory.enums.InspectionStatus;
import com.equipcare.inventory.enums.MaintenanceStatus;
import com.equipcare.inventory.enums.SanitizationStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;

/**
 * Changes the check fields of an asset for ONE readiness update (status, last / next dates, condition).
 * It does not save the asset and does not decide the operational status.
 */
@Component
public class ReadinessCheckApplier {

    /** A successful repair or inspection brings a device in one of these conditions back to GOOD. */
    private static final List<AssetCondition> REPAIRABLE_CONDITIONS = List.of(
            AssetCondition.NEEDS_REPAIR,
            AssetCondition.DAMAGED
    );

    private final AssetReadinessRules readinessRules;
    private final int defaultMaintenanceIntervalDays;
    private final int defaultCalibrationIntervalDays;

    public ReadinessCheckApplier(AssetReadinessRules readinessRules,
                                 @Value("${app.readiness.default-maintenance-interval-days}")
                                 int defaultMaintenanceIntervalDays,
                                 @Value("${app.readiness.default-calibration-interval-days}")
                                 int defaultCalibrationIntervalDays) {
        this.readinessRules = readinessRules;
        this.defaultMaintenanceIntervalDays = defaultMaintenanceIntervalDays;
        this.defaultCalibrationIntervalDays = defaultCalibrationIntervalDays;
    }

    public void apply(EquipmentAsset asset, ReadinessUpdateRequest request) {
        switch (request.getCheckType()) {
            case MAINTENANCE -> applyMaintenance(asset, request);
            case CALIBRATION -> applyCalibration(asset, request);
            case INSPECTION -> applyInspection(asset, request);
            case SANITIZATION -> applySanitization(asset, request);
        }
    }

    /** CLEARED -> last = today, next = today + interval, condition back to GOOD (or the certified condition). */
    private void applyMaintenance(EquipmentAsset asset, ReadinessUpdateRequest request) {
        MaintenanceStatus status = request.getMaintenanceStatus();
        if (status == null || status == MaintenanceStatus.NOT_REQUIRED) {
            throw new BusinessException("Please choose a maintenance status");
        }
        asset.setMaintenanceStatus(status);
        if (status != MaintenanceStatus.CLEARED) {
            return;
        }
        LocalDate today = readinessRules.today();
        asset.setLastMaintenanceDate(today);
        asset.setNextMaintenanceDate(today.plusDays(maintenanceInterval(asset)));
        if (request.getCondition() != null) {
            asset.setAssetCondition(request.getCondition());
        } else {
            restoreConditionIfRepaired(asset);
        }
    }

    /** VALID / DUE_SOON -> last = today, next = today + interval. EXPIRED -> next = yesterday. */
    private void applyCalibration(EquipmentAsset asset, ReadinessUpdateRequest request) {
        CalibrationStatus status = request.getCalibrationStatus();
        if (status == null || status == CalibrationStatus.NOT_REQUIRED) {
            throw new BusinessException("Please choose a calibration result");
        }
        asset.setCalibrationStatus(status);
        LocalDate today = readinessRules.today();
        if (status == CalibrationStatus.VALID || status == CalibrationStatus.DUE_SOON) {
            asset.setLastCalibrationDate(today);
            asset.setNextCalibrationDate(today.plusDays(calibrationInterval(asset)));
        } else if (status == CalibrationStatus.EXPIRED) {
            asset.setNextCalibrationDate(today.minusDays(1));
        }
    }

    /** FAILED -> condition NEEDS_REPAIR. PASSED -> condition GOOD if it was NEEDS_REPAIR / DAMAGED. */
    private void applyInspection(EquipmentAsset asset, ReadinessUpdateRequest request) {
        InspectionStatus status = request.getInspectionStatus();
        if (status == null || status == InspectionStatus.NOT_REQUIRED) {
            throw new BusinessException("Please choose an inspection result");
        }
        asset.setInspectionStatus(status);
        asset.setLastInspectionDate(readinessRules.today());
        if (status == InspectionStatus.FAILED) {
            asset.setAssetCondition(AssetCondition.NEEDS_REPAIR);
        } else if (status == InspectionStatus.PASSED) {
            restoreConditionIfRepaired(asset);
        }
    }

    private void applySanitization(EquipmentAsset asset, ReadinessUpdateRequest request) {
        asset.setSanitizationStatus(SanitizationStatus.CERTIFIED_CLEAN);
        asset.setLastSanitizedDate(readinessRules.today());
        if (request.getCondition() != null) {
            asset.setAssetCondition(request.getCondition());
        }
    }

    private void restoreConditionIfRepaired(EquipmentAsset asset) {
        if (REPAIRABLE_CONDITIONS.contains(asset.getAssetCondition())) {
            asset.setAssetCondition(AssetCondition.GOOD);
        }
    }

    /** The asset's own interval, else its model's default, else the configured default. */
    private int maintenanceInterval(EquipmentAsset asset) {
        if (asset.getMaintenanceIntervalDays() != null && asset.getMaintenanceIntervalDays() > 0) {
            return asset.getMaintenanceIntervalDays();
        }
        Integer modelInterval = asset.getModel().getDefaultMaintenanceIntervalDays();
        if (modelInterval != null && modelInterval > 0) {
            return modelInterval;
        }
        return defaultMaintenanceIntervalDays;
    }

    private int calibrationInterval(EquipmentAsset asset) {
        if (asset.getCalibrationIntervalDays() != null && asset.getCalibrationIntervalDays() > 0) {
            return asset.getCalibrationIntervalDays();
        }
        Integer modelInterval = asset.getModel().getDefaultCalibrationIntervalDays();
        if (modelInterval != null && modelInterval > 0) {
            return modelInterval;
        }
        return defaultCalibrationIntervalDays;
    }
}
