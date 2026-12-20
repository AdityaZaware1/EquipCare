package com.equipcare.inventory.mapper;

import com.equipcare.inventory.dto.TimelineStep;
import com.equipcare.inventory.dto.TransferAssetSummary;
import com.equipcare.inventory.dto.TransferResponse;
import com.equipcare.inventory.entity.Allocation;
import com.equipcare.inventory.entity.EquipmentAsset;
import com.equipcare.inventory.entity.Transfer;
import com.equipcare.inventory.enums.TransferStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Converts a transfer entity into the JSON object (DTO) sent to React, including its timeline.
 */
public final class TransferMapper {

    private TransferMapper() {
    }

    public static TransferResponse toTransferResponse(Transfer transfer) {
        Allocation allocation = transfer.getAllocation();
        String equipmentName = allocation.getModel().getEquipmentName();

        List<TransferAssetSummary> assets = new ArrayList<>();
        for (EquipmentAsset asset : allocation.getAssets()) {
            assets.add(new TransferAssetSummary(asset.getAssetId(), asset.getSerialNumber(), equipmentName));
        }

        return TransferResponse.builder()
                .transferId(transfer.getTransferId())
                .allocationId(allocation.getAllocationId())
                .requestId(allocation.getRequestId())
                .sourceHospitalId(transfer.getSourceHospitalId())
                .destinationHospitalId(transfer.getDestinationHospitalId())
                .equipmentName(equipmentName)
                .assets(assets)
                .logisticsUserId(transfer.getLogisticsUserId())
                .vehicleDetails(transfer.getVehicleDetails())
                .pickupDate(transfer.getPickupDate())
                .dispatchedAt(transfer.getDispatchedAt())
                .expectedDeliveryDate(transfer.getExpectedDeliveryDate())
                .deliveredAt(transfer.getDeliveredAt())
                .deliveryCondition(transfer.getDeliveryCondition())
                .transportCost(transfer.getTransportCost())
                .receivedAt(transfer.getReceivedAt())
                .receivedBy(transfer.getReceivedBy())
                .receivingCondition(transfer.getReceivingCondition())
                .receiptNotes(transfer.getReceiptNotes())
                .exceptionType(transfer.getExceptionType())
                .exceptionReason(transfer.getExceptionReason())
                .status(transfer.getStatus())
                .timeline(buildTimeline(transfer))
                .build();
    }

    /**
     * The 5 normal steps (Awaiting Logistics -> Pickup Scheduled -> In Transit -> Delivered -> Received).
     * A step is "done" when we know when it happened. A cancelled or failed transfer gets one extra last step.
     */
    private static List<TimelineStep> buildTimeline(Transfer transfer) {
        List<TimelineStep> timeline = new ArrayList<>();
        for (TransferStatus step : TransferStatus.NORMAL_STEPS) {
            LocalDateTime happenedAt = whenStepHappened(transfer, step);
            timeline.add(new TimelineStep(step.name(), step.getLabel(), happenedAt != null, happenedAt));
        }

        TransferStatus status = transfer.getStatus();
        if (status == TransferStatus.CANCELLED || status == TransferStatus.EXCEPTION) {
            String label = status.getLabel();
            if (transfer.getExceptionType() != null) {
                label = label + ": " + transfer.getExceptionType();
            }
            timeline.add(new TimelineStep(status.name(), label, true, transfer.getUpdatedAt()));
        }
        return timeline;
    }

    private static LocalDateTime whenStepHappened(Transfer transfer, TransferStatus step) {
        switch (step) {
            case PENDING_LOGISTICS:
                return transfer.getCreatedAt();
            case PICKUP_SCHEDULED:
                return startOfDay(transfer.getPickupDate());
            case IN_TRANSIT:
                return transfer.getDispatchedAt();
            case DELIVERED:
                return transfer.getDeliveredAt();
            case RECEIVED:
                return transfer.getReceivedAt();
            default:
                return null;
        }
    }

    private static LocalDateTime startOfDay(LocalDate date) {
        if (date == null) {
            return null;
        }
        return date.atStartOfDay();
    }
}
