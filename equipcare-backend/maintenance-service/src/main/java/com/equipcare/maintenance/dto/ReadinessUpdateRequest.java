package com.equipcare.maintenance.dto;

import com.equipcare.maintenance.enums.ReadinessCheckType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Body sent to inventory-service: POST /api/inventory/assets/{assetId}/readiness. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReadinessUpdateRequest {

    private ReadinessCheckType checkType;
    /** Values are inventory-service enum names, for example "CLEARED", "VALID", "PASSED", "GOOD". */
    private String maintenanceStatus;
    private String calibrationStatus;
    private String inspectionStatus;
    private String condition;
    private String referenceId;
    private String notes;
}
