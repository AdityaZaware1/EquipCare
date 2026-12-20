package com.equipcare.inventory.mapper;

import com.equipcare.inventory.dto.CategoryResponse;
import com.equipcare.inventory.entity.EquipmentCategory;

/**
 * Converts a category entity into the JSON object (DTO) sent to React.
 * Written by hand on purpose: easy to read and easy to debug.
 */
public final class CategoryMapper {

    private CategoryMapper() {
    }

    public static CategoryResponse toCategoryResponse(EquipmentCategory category, long modelCount, long assetCount) {
        return CategoryResponse.builder()
                .categoryId(category.getCategoryId())
                .categoryName(category.getCategoryName())
                .categoryCode(category.getCategoryCode())
                .description(category.getDescription())
                .calibrationApplicable(category.isCalibrationApplicable())
                .maintenanceApplicable(category.isMaintenanceApplicable())
                .defaultMaintenanceIntervalDays(category.getDefaultMaintenanceIntervalDays())
                .defaultCalibrationIntervalDays(category.getDefaultCalibrationIntervalDays())
                .poolSplitFixedPct(category.getPoolSplitFixedPct())
                .poolSplitSharingPct(category.getPoolSplitSharingPct())
                .poolSplitRentalPct(category.getPoolSplitRentalPct())
                .status(category.getStatus().name())
                .modelCount(modelCount)
                .assetCount(assetCount)
                .createdAt(category.getCreatedAt())
                .build();
    }
}
