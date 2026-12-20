package com.equipcare.inventory.mapper;

import com.equipcare.inventory.dto.ReserveResponse;
import com.equipcare.inventory.entity.EquipmentModel;
import com.equipcare.inventory.entity.HospitalReserve;
import com.equipcare.inventory.service.ReserveEvaluation;

/**
 * Converts a reserve rule + its live evaluation into the JSON object (DTO) sent to React.
 */
public final class ReserveMapper {

    private ReserveMapper() {
    }

    public static ReserveResponse toReserveResponse(HospitalReserve reserve, ReserveEvaluation evaluation) {
        EquipmentModel model = reserve.getModel();
        String modelId = null;
        String equipmentName = null;
        if (model != null) {
            modelId = model.getModelId();
            equipmentName = model.getEquipmentName();
        }

        return ReserveResponse.builder()
                .reserveId(reserve.getReserveId())
                .hospitalId(reserve.getHospitalId())
                .categoryId(reserve.getCategory().getCategoryId())
                .categoryName(reserve.getCategory().getCategoryName())
                .modelId(modelId)
                .equipmentName(equipmentName)
                .minimumQuantity(reserve.getMinimumQuantity())
                .reservePercentage(reserve.getReservePercentage())
                .criticality(reserve.getCriticality())
                .effectiveDate(reserve.getEffectiveDate())
                .approvedBy(reserve.getApprovedBy())
                .status(reserve.getStatus())
                .createdAt(reserve.getCreatedAt())
                .currentCount(evaluation.getCurrentCount())
                .usableCount(evaluation.getUsableCount())
                .requiredMinimum(evaluation.getRequiredMinimum())
                .violated(evaluation.isViolated())
                .build();
    }
}
