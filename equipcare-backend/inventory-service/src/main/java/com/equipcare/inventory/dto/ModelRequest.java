package com.equipcare.inventory.dto;

import com.equipcare.inventory.enums.RecordStatus;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Body of POST /api/inventory/models and PUT /api/inventory/models/{modelId}.
 * The service also checks: category exists and is ACTIVE, manufacturer + model number unique.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ModelRequest {

    @NotBlank
    private String categoryId;

    @NotBlank
    @Size(max = 150)
    private String equipmentName;

    @NotBlank
    @Size(max = 120)
    private String manufacturer;

    @NotBlank
    @Size(max = 120)
    private String modelNumber;

    @Size(max = 500)
    private String description;

    @Size(max = 4000)
    private String specifications;

    @Min(1)
    private Integer defaultLifespanYears;

    @Min(0)
    private Integer defaultMaintenanceIntervalDays;

    @Min(0)
    private Integer defaultCalibrationIntervalDays;

    /** Optional. Empty = ACTIVE. */
    private RecordStatus status;
}
