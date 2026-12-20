package com.equipcare.inventory.dto;

import com.equipcare.inventory.enums.AssetCondition;
import com.equipcare.inventory.enums.CalibrationStatus;
import com.equipcare.inventory.enums.InspectionStatus;
import com.equipcare.inventory.enums.MaintenanceStatus;
import com.equipcare.inventory.enums.ReadinessCheckType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Body of POST /api/inventory/assets/{assetId}/readiness (sent by maintenance-service).
 * Only the fields for the given checkType are used, for example calibrationStatus for CALIBRATION.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReadinessUpdateRequest {

    @NotNull
    private ReadinessCheckType checkType;

    private MaintenanceStatus maintenanceStatus;
    private CalibrationStatus calibrationStatus;
    private InspectionStatus inspectionStatus;

    /** Optional: the condition found (SANITIZATION, or MAINTENANCE when a ticket is certified). */
    private AssetCondition condition;

    /** The maintenance-service record this update comes from, for example MNT-000004 (written into the history). */
    @Size(max = 40)
    private String referenceId;

    @Size(max = 500)
    private String notes;
}
