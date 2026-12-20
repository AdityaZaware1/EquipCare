package com.equipcare.inventory.service;

import com.equipcare.inventory.constants.InventoryConstants;
import com.equipcare.inventory.dto.EligibilityResponse;
import com.equipcare.inventory.dto.HospitalSummary;
import com.equipcare.inventory.entity.EquipmentAsset;
import com.equipcare.inventory.enums.AssetCondition;
import com.equipcare.inventory.enums.CalibrationStatus;
import com.equipcare.inventory.enums.InspectionStatus;
import com.equipcare.inventory.enums.MaintenanceStatus;
import com.equipcare.inventory.enums.OperationalStatus;
import com.equipcare.inventory.enums.PoolType;
import com.equipcare.inventory.enums.SanitizationStatus;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * "Can this asset be shared with another hospital right now?" - ONE method reused everywhere
 * (asset list, eligible stock, allocation, dispatch). Port of Engine.getAssetEligibility (shared/core.js).
 *
 * Eligible only when ALL of these pass:
 *   hospital (if any) is ACTIVE, pool is not FIXED_RESERVE / RENTAL_POOL, status AVAILABLE,
 *   maintenance / calibration / inspection OK (when required), condition EXCELLENT or GOOD, sanitization CERTIFIED_CLEAN.
 */
@Service
public class EligibilityService {

    private static final List<MaintenanceStatus> MAINTENANCE_OK = List.of(
            MaintenanceStatus.CLEARED,
            MaintenanceStatus.NOT_REQUIRED
    );

    private static final List<CalibrationStatus> CALIBRATION_OK = List.of(
            CalibrationStatus.VALID,
            CalibrationStatus.DUE_SOON
    );

    private static final List<AssetCondition> CONDITION_OK = List.of(
            AssetCondition.EXCELLENT,
            AssetCondition.GOOD
    );

    private final AssetReadinessRules readinessRules;
    private final OrgLookupService orgLookupService;

    public EligibilityService(AssetReadinessRules readinessRules, OrgLookupService orgLookupService) {
        this.readinessRules = readinessRules;
        this.orgLookupService = orgLookupService;
    }

    /** Checks one asset. Loads the hospitals from org-service, so in a loop use check(asset, hospitalsById). */
    public EligibilityResponse check(EquipmentAsset asset) {
        return check(asset, orgLookupService.getHospitalsByIdOrEmpty());
    }

    /**
     * @param hospitalsById all hospitals from org-service (see OrgLookupService.getHospitalsByIdOrEmpty).
     *                      A hospital that is not in the map is treated as active.
     */
    public EligibilityResponse check(EquipmentAsset asset, Map<String, HospitalSummary> hospitalsById) {
        List<String> reasons = new ArrayList<>();

        String hospitalId = asset.getCurrentHospitalId();
        HospitalSummary hospital = null;
        if (hospitalId != null) {
            hospital = hospitalsById.get(hospitalId);
        }
        if (hospital != null && !InventoryConstants.ACTIVE_HOSPITAL_STATUS.equals(hospital.getStatus())) {
            reasons.add("Current hospital (" + hospital.getHospitalCode() + ") is inactive");
        }

        if (asset.getPoolType() == PoolType.FIXED_RESERVE) {
            reasons.add("Protected hospital fixed reserve");
        }
        if (asset.getPoolType() == PoolType.RENTAL_POOL) {
            reasons.add("Rental pool (excluded from internal sharing)");
        }
        if (asset.getOperationalStatus() != OperationalStatus.AVAILABLE) {
            reasons.add("Operational status: " + asset.getOperationalStatus());
        }

        reasons.addAll(findReadinessProblems(asset));
        return new EligibilityResponse(reasons.isEmpty(), reasons);
    }

    /**
     * The technical safety checks only: maintenance, calibration, inspection, condition, sanitization.
     * Used inside check() and again just before a transfer is dispatched
     * (at dispatch the asset is RESERVED, so the status check must not be repeated there).
     */
    public List<String> findReadinessProblems(EquipmentAsset asset) {
        List<String> problems = new ArrayList<>();

        if (asset.isMaintenanceRequired() && !MAINTENANCE_OK.contains(asset.getMaintenanceStatus())) {
            problems.add("Maintenance: " + asset.getMaintenanceStatus());
        }
        if (asset.isCalibrationRequired()) {
            addCalibrationProblem(asset, problems);
        }
        if (asset.isInspectionRequired() && asset.getInspectionStatus() != InspectionStatus.PASSED) {
            problems.add("Inspection: " + asset.getInspectionStatus());
        }
        if (!CONDITION_OK.contains(asset.getAssetCondition())) {
            problems.add("Condition: " + asset.getAssetCondition());
        }
        if (asset.getSanitizationStatus() != SanitizationStatus.CERTIFIED_CLEAN) {
            problems.add("Sanitization: " + asset.getSanitizationStatus());
        }
        return problems;
    }

    /** Calibration must be VALID or DUE_SOON, and its next date must not be in the past. */
    private void addCalibrationProblem(EquipmentAsset asset, List<String> problems) {
        if (!CALIBRATION_OK.contains(asset.getCalibrationStatus())) {
            problems.add("Calibration: " + asset.getCalibrationStatus());
        } else if (readinessRules.isCalibrationExpired(asset)) {
            problems.add("Calibration expired " + asset.getNextCalibrationDate());
        }
    }
}
