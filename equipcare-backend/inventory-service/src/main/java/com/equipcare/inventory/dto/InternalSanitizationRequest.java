package com.equipcare.inventory.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Body sent to maintenance-service: POST /api/maintenance/sanitization/requests/internal.
 * equipmentName and serialNumber are sent too, so maintenance-service does not need to call us back.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InternalSanitizationRequest {

    private String assetId;
    private String hospitalId;
    private String reason;
    private String equipmentName;
    private String serialNumber;
}
