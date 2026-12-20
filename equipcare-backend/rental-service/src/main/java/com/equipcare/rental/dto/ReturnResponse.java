package com.equipcare.rental.dto;

import com.equipcare.rental.enums.ReturnCondition;
import com.equipcare.rental.enums.ReturnStatus;
import com.equipcare.rental.enums.ReturnType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** A return as React sees it: every column + the rental's display name, contract and renter name. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReturnResponse {

    private String returnId;
    private String rentalId;
    private String contractNo;
    private String renterId;
    private String renterName;
    private String hospitalId;
    private String assetId;
    private String catalogItemId;
    private String displayName;
    private ReturnType returnType;
    private ReturnStatus status;
    private LocalDate preferredDate;
    private String pickupAddress;
    private String reason;
    private String pickupJobId;
    private ReturnCondition receiptCondition;
    private String receiptNotes;
    private String receivedBy;
    private LocalDateTime receivedAt;
    private String postReturnTicketId;
    private String postReturnSanitizationId;
    private LocalDateTime completedAt;
    private String createdBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
