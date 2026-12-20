package com.equipcare.rental.mapper;

import com.equipcare.rental.dto.ExtensionResponse;
import com.equipcare.rental.dto.RecallResponse;
import com.equipcare.rental.dto.ReturnResponse;
import com.equipcare.rental.entity.Recall;
import com.equipcare.rental.entity.Rental;
import com.equipcare.rental.entity.RentalExtension;
import com.equipcare.rental.entity.ReturnRequest;
import com.equipcare.rental.enums.ReturnStatus;

/** Converts extensions, returns and recalls (Phase 6) into the JSON objects (DTOs) sent to React. */
public final class RentalOperationsMapper {

    private RentalOperationsMapper() {
    }

    public static ExtensionResponse toExtensionResponse(RentalExtension extension) {
        return ExtensionResponse.builder()
                .extensionId(extension.getExtensionId())
                .rentalId(extension.getRentalId())
                .renterId(extension.getRenterId())
                .hospitalId(extension.getHospitalId())
                .requestedEndDate(extension.getRequestedEndDate())
                .previousEndDate(extension.getPreviousEndDate())
                .addedDays(extension.getAddedDays())
                .addedCost(extension.getAddedCost())
                .reason(extension.getReason())
                .status(extension.getStatus())
                .decisionNotes(extension.getDecisionNotes())
                .decidedBy(extension.getDecidedBy())
                .decidedAt(extension.getDecidedAt())
                .requestedBy(extension.getRequestedBy())
                .createdAt(extension.getCreatedAt())
                .build();
    }

    /**
     * @param rental      the return's rental (for contract, renter name, catalog item); may be null
     * @param displayName the catalog item's display name; may be null
     */
    public static ReturnResponse toReturnResponse(ReturnRequest returnRequest, Rental rental, String displayName) {
        ReturnResponse response = ReturnResponse.builder()
                .returnId(returnRequest.getReturnId())
                .rentalId(returnRequest.getRentalId())
                .renterId(returnRequest.getRenterId())
                .hospitalId(returnRequest.getHospitalId())
                .assetId(returnRequest.getAssetId())
                .displayName(displayName)
                .returnType(returnRequest.getReturnType())
                .status(returnRequest.getStatus())
                .preferredDate(returnRequest.getPreferredDate())
                .pickupAddress(returnRequest.getPickupAddress())
                .reason(returnRequest.getReason())
                .pickupJobId(returnRequest.getPickupJobId())
                .receiptCondition(returnRequest.getReceiptCondition())
                .receiptNotes(returnRequest.getReceiptNotes())
                .receivedBy(returnRequest.getReceivedBy())
                .receivedAt(returnRequest.getReceivedAt())
                .postReturnTicketId(returnRequest.getPostReturnTicketId())
                .postReturnSanitizationId(returnRequest.getPostReturnSanitizationId())
                .completedAt(returnRequest.getCompletedAt())
                .createdBy(returnRequest.getCreatedBy())
                .createdAt(returnRequest.getCreatedAt())
                .updatedAt(returnRequest.getUpdatedAt())
                .build();
        if (rental != null) {
            response.setContractNo(rental.getContractNo());
            response.setRenterName(rental.getRenterName());
            response.setCatalogItemId(rental.getCatalogItemId());
        }
        return response;
    }

    /**
     * @param rental       may be null
     * @param displayName  may be null
     * @param returnStatus the status of the recall's return; may be null
     */
    public static RecallResponse toRecallResponse(Recall recall, Rental rental, String displayName,
                                                  ReturnStatus returnStatus) {
        RecallResponse response = RecallResponse.builder()
                .recallId(recall.getRecallId())
                .rentalId(recall.getRentalId())
                .returnId(recall.getReturnId())
                .hospitalId(recall.getHospitalId())
                .displayName(displayName)
                .reason(recall.getReason())
                .urgency(recall.getUrgency())
                .notes(recall.getNotes())
                .recalledBy(recall.getRecalledBy())
                .recalledAt(recall.getRecalledAt())
                .returnStatus(returnStatus)
                .build();
        if (rental != null) {
            response.setAssetId(rental.getAssetId());
            response.setRenterId(rental.getRenterId());
            response.setRenterName(rental.getRenterName());
        }
        return response;
    }
}
