package com.equipcare.inventory.mapper;

import com.equipcare.inventory.dto.AllocationResponse;
import com.equipcare.inventory.dto.RequestResponse;
import com.equipcare.inventory.entity.EquipmentRequest;

import java.util.List;

/**
 * Converts an equipment request entity into the JSON object (DTO) sent to React.
 */
public final class RequestMapper {

    private RequestMapper() {
    }

    public static RequestResponse toRequestResponse(EquipmentRequest request, List<AllocationResponse> allocations) {
        return RequestResponse.builder()
                .requestId(request.getRequestId())
                .hospitalId(request.getHospitalId())
                .requestedBy(request.getRequestedBy())
                .modelId(request.getModel().getModelId())
                .equipmentName(request.getModel().getEquipmentName())
                .categoryId(request.getCategory().getCategoryId())
                .categoryName(request.getCategory().getCategoryName())
                .quantity(request.getQuantity())
                .fulfilledQuantity(request.getFulfilledQuantity())
                .remainingQuantity(request.getRemainingQuantity())
                .priority(request.getPriority())
                .purpose(request.getPurpose())
                .requiredBy(request.getRequiredBy())
                .specialSpecifications(request.getSpecialSpecifications())
                .notes(request.getNotes())
                .status(request.getStatus())
                .decisionNotes(request.getDecisionNotes())
                .decidedBy(request.getDecidedBy())
                .decidedAt(request.getDecidedAt())
                .createdAt(request.getCreatedAt())
                .allocations(allocations)
                .build();
    }
}
