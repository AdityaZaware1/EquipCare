package com.equipcare.maintenance.dto;

import com.equipcare.maintenance.enums.CalibrationResult;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** One calibration record as JSON. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CalibrationRecordResponse {

    private String calibrationId;
    private String assetId;
    private String hospitalId;
    private String equipmentName;
    private String serialNumber;
    private CalibrationResult resultStatus;
    private String certificateNo;
    private LocalDate nextDueDate;
    private String notes;
    private String technicianId;
    private LocalDateTime performedAt;
}
