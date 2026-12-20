package com.equipcare.inventory.mapper;

import com.equipcare.inventory.dto.AssetHistoryResponse;
import com.equipcare.inventory.dto.AssetResponse;
import com.equipcare.inventory.dto.EligibilityResponse;
import com.equipcare.inventory.entity.AssetHistory;
import com.equipcare.inventory.entity.EquipmentAsset;
import com.equipcare.inventory.entity.EquipmentCategory;
import com.equipcare.inventory.entity.EquipmentModel;
import com.equipcare.inventory.enums.PoolType;

/**
 * Converts asset and asset-history entities into the JSON objects (DTOs) sent to React.
 */
public final class AssetMapper {

    private AssetMapper() {
    }

    /**
     * @param maintenanceBlocked worked out by AssetReadinessRules (it needs today's date,
     *                           so the mapper does not calculate it itself)
     * @param eligibility        worked out by EligibilityService
     */
    public static AssetResponse toAssetResponse(EquipmentAsset asset,
                                                boolean maintenanceBlocked,
                                                EligibilityResponse eligibility) {
        EquipmentModel model = asset.getModel();
        EquipmentCategory category = model.getCategory();
        PoolType poolType = asset.getPoolType();

        return AssetResponse.builder()
                .assetId(asset.getAssetId())
                .modelId(model.getModelId())
                .equipmentName(model.getEquipmentName())
                .manufacturer(model.getManufacturer())
                .modelNumber(model.getModelNumber())
                .categoryId(category.getCategoryId())
                .categoryName(category.getCategoryName())
                .categoryCode(category.getCategoryCode())
                .serialNumber(asset.getSerialNumber())
                .currentHospitalId(asset.getCurrentHospitalId())
                .locationLabel(asset.getLocationLabel())
                .poolType(poolType)
                .designatedReserveHospitalId(asset.getDesignatedReserveHospitalId())
                .shareable(poolType == PoolType.INTERNAL_SHARING)
                .rentable(poolType == PoolType.RENTAL_POOL)
                .emergencyReserve(poolType == PoolType.FIXED_RESERVE)
                .operationalStatus(asset.getOperationalStatus())
                .maintenanceStatus(asset.getMaintenanceStatus())
                .calibrationStatus(asset.getCalibrationStatus())
                .inspectionStatus(asset.getInspectionStatus())
                .sanitizationStatus(asset.getSanitizationStatus())
                .condition(asset.getAssetCondition())
                .custodyStatus(asset.getCustodyStatus())
                .maintenanceRequired(asset.isMaintenanceRequired())
                .calibrationRequired(asset.isCalibrationRequired())
                .inspectionRequired(asset.isInspectionRequired())
                .maintenanceIntervalDays(asset.getMaintenanceIntervalDays())
                .calibrationIntervalDays(asset.getCalibrationIntervalDays())
                .purchaseDate(asset.getPurchaseDate())
                .purchaseCost(asset.getPurchaseCost())
                .supplierName(asset.getSupplierName())
                .warrantyExpiryDate(asset.getWarrantyExpiryDate())
                .invoiceReference(asset.getInvoiceReference())
                .lastMaintenanceDate(asset.getLastMaintenanceDate())
                .nextMaintenanceDate(asset.getNextMaintenanceDate())
                .lastCalibrationDate(asset.getLastCalibrationDate())
                .nextCalibrationDate(asset.getNextCalibrationDate())
                .lastInspectionDate(asset.getLastInspectionDate())
                .lastSanitizedDate(asset.getLastSanitizedDate())
                .maintenanceBlocked(maintenanceBlocked)
                .eligibility(eligibility)
                .createdAt(asset.getCreatedAt())
                .build();
    }

    public static AssetHistoryResponse toHistoryResponse(AssetHistory history) {
        return AssetHistoryResponse.builder()
                .historyId(history.getHistoryId())
                .assetId(history.getAssetId())
                .eventType(history.getEventType())
                .fromHospitalId(history.getFromHospitalId())
                .toHospitalId(history.getToHospitalId())
                .referenceId(history.getReferenceId())
                .notes(history.getNotes())
                .performedBy(history.getPerformedBy())
                .eventAt(history.getEventAt())
                .build();
    }
}
