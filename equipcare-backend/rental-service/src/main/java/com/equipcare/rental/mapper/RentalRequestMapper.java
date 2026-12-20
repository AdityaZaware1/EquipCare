package com.equipcare.rental.mapper;

import com.equipcare.rental.dto.RentalRequestResponse;
import com.equipcare.rental.dto.RentalResponse;
import com.equipcare.rental.entity.Rental;
import com.equipcare.rental.entity.RentalRequest;

/** Converts rental requests and rentals into the JSON objects (DTOs) sent to React. */
public final class RentalRequestMapper {

    private RentalRequestMapper() {
    }

    /**
     * @param displayName  from the catalog item
     * @param hospitalName from org-service (may be null when it is down)
     * @param rentalId     null until the request is approved
     */
    public static RentalRequestResponse toRequestResponse(RentalRequest request, String displayName,
                                                          String hospitalName, String rentalId) {
        return RentalRequestResponse.builder()
                .requestId(request.getRequestId())
                .contractNo(request.getContractNo())
                .renterId(request.getRenterId())
                .renterName(request.getRenterName())
                .catalogItemId(request.getCatalogItemId())
                .displayName(displayName)
                .assetId(request.getAssetId())
                .hospitalId(request.getHospitalId())
                .hospitalName(hospitalName)
                .facilityName(request.getFacilityName())
                .deliveryAddress(request.getDeliveryAddress())
                .startDate(request.getStartDate())
                .endDate(request.getEndDate())
                .durationDays(request.getDurationDays())
                .dailyRate(request.getDailyRate())
                .rentalCost(request.getRentalCost())
                .securityDeposit(request.getSecurityDeposit())
                .status(request.getStatus())
                .notes(request.getNotes())
                .decisionNotes(request.getDecisionNotes())
                .decidedBy(request.getDecidedBy())
                .decidedAt(request.getDecidedAt())
                .rentalId(rentalId)
                .createdAt(request.getCreatedAt())
                .updatedAt(request.getUpdatedAt())
                .build();
    }

    public static RentalResponse toRentalResponse(Rental rental, String displayName, String hospitalName) {
        return RentalResponse.builder()
                .rentalId(rental.getRentalId())
                .requestId(rental.getRequestId())
                .contractNo(rental.getContractNo())
                .renterId(rental.getRenterId())
                .renterName(rental.getRenterName())
                .catalogItemId(rental.getCatalogItemId())
                .displayName(displayName)
                .assetId(rental.getAssetId())
                .hospitalId(rental.getHospitalId())
                .hospitalName(hospitalName)
                .facilityName(rental.getFacilityName())
                .deliveryAddress(rental.getDeliveryAddress())
                .startDate(rental.getStartDate())
                .endDate(rental.getEndDate())
                .totalCost(rental.getTotalCost())
                .status(rental.getStatus())
                .deliveryJobId(rental.getDeliveryJobId())
                .createdAt(rental.getCreatedAt())
                .updatedAt(rental.getUpdatedAt())
                .build();
    }
}
