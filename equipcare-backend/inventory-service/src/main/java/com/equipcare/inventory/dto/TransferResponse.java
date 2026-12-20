package com.equipcare.inventory.dto;

import com.equipcare.inventory.enums.ReceivingCondition;
import com.equipcare.inventory.enums.TransferExceptionType;
import com.equipcare.inventory.enums.TransferStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** A transfer as React sees it, with its assets and a ready-made timeline. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TransferResponse {

    private String transferId;
    private String allocationId;
    private String requestId;
    private String sourceHospitalId;
    private String destinationHospitalId;
    private String equipmentName;
    private List<TransferAssetSummary> assets;
    private String logisticsUserId;
    private String vehicleDetails;
    private LocalDate pickupDate;
    private LocalDateTime dispatchedAt;
    private LocalDate expectedDeliveryDate;
    private LocalDateTime deliveredAt;
    private ReceivingCondition deliveryCondition;
    private BigDecimal transportCost;
    private LocalDateTime receivedAt;
    private String receivedBy;
    private ReceivingCondition receivingCondition;
    private String receiptNotes;
    private TransferExceptionType exceptionType;
    private String exceptionReason;
    private TransferStatus status;
    private List<TimelineStep> timeline;
}
