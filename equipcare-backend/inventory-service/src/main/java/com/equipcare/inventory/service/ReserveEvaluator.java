package com.equipcare.inventory.service;

import com.equipcare.inventory.entity.EquipmentAsset;
import com.equipcare.inventory.entity.HospitalReserve;
import com.equipcare.inventory.enums.OperationalStatus;
import com.equipcare.inventory.enums.PoolType;
import com.equipcare.inventory.enums.RecordStatus;
import com.equipcare.inventory.repository.EquipmentAssetRepository;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Checks a hospital reserve rule against the assets the hospital has right now.
 * Port of Engine.evaluateHospitalReserve (shared/core.js), same meaning:
 *
 *   currentCount    = the hospital's units of that category (or model), without RENTAL_POOL and RETIRED/LOST
 *   usableCount     = of those, the units not RESERVED / IN_TRANSIT / waiting for maintenance, calibration,
 *                     inspection or sanitization / QUARANTINED
 *   requiredMinimum = max(minimumQuantity, ceil(currentCount x reservePercentage / 100))
 *   violated        = usableCount < requiredMinimum   (only for ACTIVE rules)
 *
 * Bug fixed from the prototype: a rule for ONE model now counts only that model
 * (the prototype counted the whole category).
 */
@Component
public class ReserveEvaluator {

    /** Units with these statuses do not count in the whole-stock number at all. */
    private static final List<OperationalStatus> GONE_STATUSES = List.of(
            OperationalStatus.RETIRED,
            OperationalStatus.LOST
    );

    /** Units with these statuses are owned by the hospital but cannot be used right now. */
    private static final List<OperationalStatus> NOT_USABLE_STATUSES = List.of(
            OperationalStatus.RESERVED,
            OperationalStatus.IN_TRANSIT,
            OperationalStatus.MAINTENANCE,
            OperationalStatus.QUARANTINED,
            OperationalStatus.CALIBRATION_DUE,
            OperationalStatus.INSPECTION_PENDING,
            OperationalStatus.SANITIZATION_PENDING
    );

    private static final double PERCENT_DIVISOR = 100.0;

    private final EquipmentAssetRepository equipmentAssetRepository;

    public ReserveEvaluator(EquipmentAssetRepository equipmentAssetRepository) {
        this.equipmentAssetRepository = equipmentAssetRepository;
    }

    /** Loads the hospital's assets and evaluates the rule. */
    public ReserveEvaluation evaluate(HospitalReserve reserve) {
        List<EquipmentAsset> hospitalAssets =
                equipmentAssetRepository.findByCurrentHospitalIdOrderByAssetIdAsc(reserve.getHospitalId());
        return evaluate(reserve, hospitalAssets);
    }

    /** Evaluates the rule against a list of assets that are already loaded (all from the rule's hospital). */
    public ReserveEvaluation evaluate(HospitalReserve reserve, List<EquipmentAsset> hospitalAssets) {
        int currentCount = 0;
        int usableCount = 0;

        for (EquipmentAsset asset : hospitalAssets) {
            if (!countsForRule(asset, reserve)) {
                continue;
            }
            currentCount++;
            if (!NOT_USABLE_STATUSES.contains(asset.getOperationalStatus())) {
                usableCount++;
            }
        }

        int percentageMinimum = (int) Math.ceil(currentCount * reserve.getReservePercentage() / PERCENT_DIVISOR);
        int requiredMinimum = Math.max(reserve.getMinimumQuantity(), percentageMinimum);
        boolean ruleIsActive = reserve.getStatus() == RecordStatus.ACTIVE;
        boolean violated = ruleIsActive && usableCount < requiredMinimum;

        return new ReserveEvaluation(currentCount, usableCount, requiredMinimum, violated);
    }

    /** Does this asset belong to the rule (same hospital, same category/model, not rental, not retired/lost)? */
    private boolean countsForRule(EquipmentAsset asset, HospitalReserve reserve) {
        if (!reserve.getHospitalId().equals(asset.getCurrentHospitalId())) {
            return false;
        }
        if (asset.getPoolType() == PoolType.RENTAL_POOL) {
            return false;
        }
        if (GONE_STATUSES.contains(asset.getOperationalStatus())) {
            return false;
        }

        String assetCategoryId = asset.getModel().getCategory().getCategoryId();
        if (!assetCategoryId.equals(reserve.getCategory().getCategoryId())) {
            return false;
        }

        // A rule without a model covers the whole category.
        if (reserve.getModel() == null) {
            return true;
        }
        return reserve.getModel().getModelId().equals(asset.getModel().getModelId());
    }
}
