package com.equipcare.maintenance.dto;

import com.equipcare.maintenance.enums.InspectionResult;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** One inspection record as JSON. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InspectionRecordResponse {

    private String inspectionId;
    private String assetId;
    private String hospitalId;
    private String equipmentName;
    private String serialNumber;
    private InspectionResult result;
    private Integer checklistScore;
    private String notes;
    private String inspectorId;
    private LocalDateTime performedAt;
}
