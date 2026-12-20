package com.equipcare.inventory.mapper;

import com.equipcare.inventory.dto.ModelResponse;
import com.equipcare.inventory.entity.EquipmentCategory;
import com.equipcare.inventory.entity.EquipmentModel;

/**
 * Converts a model entity into the JSON object (DTO) sent to React.
 */
public final class ModelMapper {

    private ModelMapper() {
    }

    public static ModelResponse toModelResponse(EquipmentModel model, long assetCount) {
        EquipmentCategory category = model.getCategory();
        return ModelResponse.builder()
                .modelId(model.getModelId())
                .categoryId(category.getCategoryId())
                .categoryName(category.getCategoryName())
                .categoryCode(category.getCategoryCode())
                .equipmentName(model.getEquipmentName())
                .manufacturer(model.getManufacturer())
                .modelNumber(model.getModelNumber())
                .description(model.getDescription())
                .specifications(model.getSpecifications())
                .defaultLifespanYears(model.getDefaultLifespanYears())
                .defaultMaintenanceIntervalDays(model.getDefaultMaintenanceIntervalDays())
                .defaultCalibrationIntervalDays(model.getDefaultCalibrationIntervalDays())
                .status(model.getStatus().name())
                .assetCount(assetCount)
                .createdAt(model.getCreatedAt())
                .build();
    }
}
