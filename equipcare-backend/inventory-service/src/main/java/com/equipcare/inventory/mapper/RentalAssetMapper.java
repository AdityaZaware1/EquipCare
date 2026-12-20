package com.equipcare.inventory.mapper;

import com.equipcare.inventory.dto.RentalAssetView;
import com.equipcare.inventory.entity.EquipmentAsset;
import com.equipcare.inventory.entity.EquipmentModel;

/** Converts an asset into the short RentalAssetView (no purchase data). */
public final class RentalAssetMapper {

    private RentalAssetMapper() {
    }

    /** @param maintenanceBlocked worked out by AssetReadinessRules (it needs today's date) */
    public static RentalAssetView toRentalAssetView(EquipmentAsset asset, boolean maintenanceBlocked) {
        EquipmentModel model = asset.getModel();
        return RentalAssetView.builder()
                .assetId(asset.getAssetId())
                .modelId(model.getModelId())
                .modelName(model.getEquipmentName())
                .modelNumber(model.getModelNumber())
                .manufacturer(model.getManufacturer())
                .categoryName(model.getCategory().getCategoryName())
                .serialNumber(asset.getSerialNumber())
                .hospitalId(asset.getCurrentHospitalId())
                .operationalStatus(asset.getOperationalStatus())
                .maintenanceBlocked(maintenanceBlocked)
                .sanitizationStatus(asset.getSanitizationStatus())
                .condition(asset.getAssetCondition())
                .lastSanitizedDate(asset.getLastSanitizedDate())
                .nextCalibrationDate(asset.getNextCalibrationDate())
                .nextMaintenanceDate(asset.getNextMaintenanceDate())
                .build();
    }
}
