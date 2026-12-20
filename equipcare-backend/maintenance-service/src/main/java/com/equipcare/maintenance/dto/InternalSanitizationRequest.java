package com.equipcare.maintenance.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Body of POST /api/maintenance/sanitization/requests/internal (sent by inventory-service after "release for sanitization"). */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InternalSanitizationRequest {

    @NotBlank
    private String assetId;

    private String hospitalId;

    @Size(max = 500)
    private String reason;

    /** Optional snapshots: when missing, they are read from inventory-service. */
    private String equipmentName;
    private String serialNumber;
}
