package com.equipcare.inventory.mapper;

import com.equipcare.inventory.dto.AllocationResponse;
import com.equipcare.inventory.entity.Allocation;
import com.equipcare.inventory.entity.EquipmentAsset;
import com.equipcare.inventory.entity.Transfer;

import java.util.ArrayList;
import java.util.List;

/**
 * Converts an allocation entity into the JSON object (DTO) sent to React.
 */
public final class AllocationMapper {

    private AllocationMapper() {
    }

    /** @param transfer the allocation's transfer, or null when there is none */
    public static AllocationResponse toAllocationResponse(Allocation allocation, Transfer transfer) {
        List<String> assetIds = new ArrayList<>();
        for (EquipmentAsset asset : allocation.getAssets()) {
            assetIds.add(asset.getAssetId());
        }

        AllocationResponse response = AllocationResponse.builder()
                .allocationId(allocation.getAllocationId())
                .requestId(allocation.getRequestId())
                .sourceHospitalId(allocation.getSourceHospitalId())
                .destinationHospitalId(allocation.getDestinationHospitalId())
                .modelId(allocation.getModel().getModelId())
                .equipmentName(allocation.getModel().getEquipmentName())
                .assetIds(assetIds)
                .allocatedBy(allocation.getAllocatedBy())
                .allocationDate(allocation.getAllocationDate())
                .expectedDeliveryDate(allocation.getExpectedDeliveryDate())
                .status(allocation.getStatus())
                .notes(allocation.getNotes())
                .build();

        if (transfer != null) {
            response.setTransferId(transfer.getTransferId());
            response.setTransferStatus(transfer.getStatus());
        }
        return response;
    }
}
