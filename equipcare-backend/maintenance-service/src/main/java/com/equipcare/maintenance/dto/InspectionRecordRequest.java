package com.equipcare.maintenance.dto;

import com.equipcare.maintenance.enums.InspectionResult;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Body of POST /api/maintenance/assets/{assetId}/inspection. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InspectionRecordRequest {

    @NotNull
    private InspectionResult result;

    @NotNull
    @Min(0)
    @Max(100)
    private Integer checklistScore;

    @Size(max = 1000)
    private String notes;
}
