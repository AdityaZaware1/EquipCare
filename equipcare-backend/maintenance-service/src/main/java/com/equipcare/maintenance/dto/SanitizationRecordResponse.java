package com.equipcare.maintenance.dto;

import com.equipcare.maintenance.enums.EquipmentCondition;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** One sanitization certificate as JSON. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SanitizationRecordResponse {

    private String sanitizationId;
    private String certificateNo;
    private String assetId;
    private String hospitalId;
    private String equipmentName;
    private String serialNumber;
    private String requestId;
    private String protocol;
    private EquipmentCondition assetCondition;
    private String notes;
    private String performedBy;
    private LocalDateTime performedAt;
}
