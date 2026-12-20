package com.equipcare.maintenance.dto;

import com.equipcare.maintenance.enums.SanitizationRequestStatus;
import com.equipcare.maintenance.enums.SanitizationSource;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** One sanitization request as JSON. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SanitizationRequestResponse {

    private String requestId;
    private String assetId;
    private String hospitalId;
    private String equipmentName;
    private String serialNumber;
    private SanitizationSource source;
    private String rentalId;
    private String raisedByUserId;
    private LocalDate preferredDate;
    private String reason;
    private String notes;
    private SanitizationRequestStatus status;
    private String certificateNo;
    private LocalDateTime createdAt;
    private LocalDateTime completedAt;
}
