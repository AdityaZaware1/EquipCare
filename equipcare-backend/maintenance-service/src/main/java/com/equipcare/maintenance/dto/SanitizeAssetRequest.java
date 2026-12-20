package com.equipcare.maintenance.dto;

import com.equipcare.maintenance.enums.EquipmentCondition;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Body of POST /api/maintenance/sanitization/assets/{assetId}. Every field is optional. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SanitizeAssetRequest {

    private String requestId;

    @Size(max = 200)
    private String protocol;

    private EquipmentCondition condition;

    @Size(max = 1000)
    private String notes;
}
