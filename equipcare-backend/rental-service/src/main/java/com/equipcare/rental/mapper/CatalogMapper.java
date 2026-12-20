package com.equipcare.rental.mapper;

import com.equipcare.rental.dto.CatalogItemResponse;
import com.equipcare.rental.dto.HospitalSummary;
import com.equipcare.rental.dto.RentalAssetView;
import com.equipcare.rental.entity.CatalogItem;

import java.util.List;

/** Builds the CatalogItemResponse from the catalog item + the asset (inventory) + the hospital (org). */
public final class CatalogMapper {

    private CatalogMapper() {
    }

    /**
     * @param asset    may be null (inventory down, or asset no longer in the rental pool): device fields stay empty
     * @param hospital may be null (org-service down): hospital name and code stay empty
     */
    public static CatalogItemResponse toResponse(CatalogItem item, RentalAssetView asset, HospitalSummary hospital,
                                                 List<String> notBookableReasons, boolean inCart) {
        CatalogItemResponse response = CatalogItemResponse.builder()
                .catalogItemId(item.getCatalogItemId())
                .assetId(item.getAssetId())
                .displayName(item.getDisplayName())
                .rentalCategory(item.getRentalCategory())
                .hospitalId(item.getHospitalId())
                .dailyRate(item.getDailyRate())
                .securityDeposit(item.getSecurityDeposit())
                .minRentalDays(item.getMinRentalDays())
                .deliveryAvailable(item.isDeliveryAvailable())
                .tag(item.getTag())
                .description(item.getDescription())
                .catalogStatus(item.getCatalogStatus())
                .published(item.isPublished())
                .bookable(notBookableReasons.isEmpty())
                .notBookableReasons(notBookableReasons)
                .inCart(inCart)
                .build();
        if (hospital != null) {
            response.setHospitalName(hospital.getHospitalName());
            response.setHospitalCode(hospital.getHospitalCode());
        }
        if (asset != null) {
            copyAssetFields(asset, response);
        }
        return response;
    }

    private static void copyAssetFields(RentalAssetView asset, CatalogItemResponse response) {
        response.setModelName(asset.getModelName());
        response.setModelNumber(asset.getModelNumber());
        response.setManufacturer(asset.getManufacturer());
        response.setSerialNumber(asset.getSerialNumber());
        response.setCondition(asset.getCondition());
        response.setSanitizationStatus(asset.getSanitizationStatus());
        response.setLastSanitizedDate(asset.getLastSanitizedDate());
        response.setNextCalibrationDate(asset.getNextCalibrationDate());
        response.setNextMaintenanceDate(asset.getNextMaintenanceDate());
    }
}
