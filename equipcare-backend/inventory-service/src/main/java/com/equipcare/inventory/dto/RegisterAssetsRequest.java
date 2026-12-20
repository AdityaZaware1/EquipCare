package com.equipcare.inventory.dto;

import com.equipcare.inventory.enums.AssetCondition;
import com.equipcare.inventory.enums.CalibrationStatus;
import com.equipcare.inventory.enums.InspectionStatus;
import com.equipcare.inventory.enums.PoolType;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Body of POST /api/inventory/assets/batch: register several units of ONE model at once.
 * React sends one serial number and one condition per unit.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RegisterAssetsRequest {

    @NotBlank
    private String modelId;

    /** The upper limit comes from application.yml (app.registration.max-batch-size) and is checked in the service. */
    @NotNull
    @Min(1)
    private Integer quantity;

    @NotNull
    private PoolType poolType;

    /** Null (or "CENTRAL") = central warehouse. Required for FIXED_RESERVE. */
    private String hospitalId;

    @Size(max = 150)
    private String locationLabel;

    @NotNull
    private List<String> serialNumbers;

    @NotNull
    private List<AssetCondition> conditions;

    /** Optional. Empty = today. */
    private LocalDate purchaseDate;

    /** Cost of ONE unit. */
    @PositiveOrZero
    private BigDecimal purchaseCost;

    @Size(max = 150)
    private String supplierName;

    /** Optional. Empty = purchase date + app.registration.default-warranty-days. */
    private LocalDate warrantyExpiryDate;

    @Size(max = 150)
    private String invoiceReference;

    private boolean maintenanceRequired;
    private boolean calibrationRequired;
    private boolean inspectionRequired;

    /** Optional. Empty = the model's default interval. */
    @Min(1)
    private Integer maintenanceIntervalDays;

    @Min(1)
    private Integer calibrationIntervalDays;

    /** Only used when inspection is required. Empty = PENDING. */
    private InspectionStatus initialInspectionStatus;

    /** Only used when calibration is required. Empty = PENDING. */
    private CalibrationStatus initialCalibrationStatus;
}
