package com.equipcare.inventory.dto;

import com.equipcare.inventory.enums.RecordStatus;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Body of POST /api/inventory/categories and PUT /api/inventory/categories/{categoryId}.
 * The service also checks: name and code unique, splits total 100, intervals at least 1 when they apply.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CategoryRequest {

    @NotBlank
    @Size(max = 120)
    private String categoryName;

    /** 2 to 5 letters. Saved in uppercase. */
    @NotBlank
    @Pattern(regexp = "^[A-Za-z]{2,5}$", message = "must be 2 to 5 letters")
    private String categoryCode;

    @Size(max = 500)
    private String description;

    @NotNull
    private Boolean calibrationApplicable;

    @NotNull
    private Boolean maintenanceApplicable;

    @NotNull
    @Min(0)
    private Integer defaultMaintenanceIntervalDays;

    @NotNull
    @Min(0)
    private Integer defaultCalibrationIntervalDays;

    @NotNull
    @Min(0)
    @Max(100)
    private Integer poolSplitFixedPct;

    @NotNull
    @Min(0)
    @Max(100)
    private Integer poolSplitSharingPct;

    @NotNull
    @Min(0)
    @Max(100)
    private Integer poolSplitRentalPct;

    /** Optional. Empty = ACTIVE. */
    private RecordStatus status;
}
