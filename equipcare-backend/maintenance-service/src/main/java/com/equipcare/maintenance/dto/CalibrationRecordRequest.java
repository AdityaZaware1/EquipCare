package com.equipcare.maintenance.dto;

import com.equipcare.maintenance.enums.CalibrationResult;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Body of POST /api/maintenance/assets/{assetId}/calibration. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CalibrationRecordRequest {

    @NotNull
    private CalibrationResult resultStatus;

    /** Required when resultStatus is VALID or DUE_SOON (checked in BiomedOutcomeService). */
    @Size(max = 60)
    private String certificateNo;

    @Size(max = 1000)
    private String notes;
}
