package com.equipcare.rental.dto;

import com.equipcare.rental.enums.RentalRequestStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** A rental request as React sees it: every column + display name, hospital name and rental id. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RentalRequestResponse {

    private String requestId;
    private String contractNo;
    private String renterId;
    private String renterName;
    private String catalogItemId;
    private String displayName;
    private String assetId;
    private String hospitalId;
    private String hospitalName;
    private String facilityName;
    private String deliveryAddress;
    private LocalDate startDate;
    private LocalDate endDate;
    private int durationDays;
    private BigDecimal dailyRate;
    private BigDecimal rentalCost;
    private BigDecimal securityDeposit;
    private RentalRequestStatus status;
    private String notes;
    private String decisionNotes;
    private String decidedBy;
    private LocalDateTime decidedAt;
    /** Filled when the request was approved. */
    private String rentalId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
