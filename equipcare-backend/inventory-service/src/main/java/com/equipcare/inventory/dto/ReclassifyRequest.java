package com.equipcare.inventory.dto;

import com.equipcare.inventory.enums.PoolType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Body of POST /api/inventory/assets/{assetId}/reclassify: move an asset to another pool. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReclassifyRequest {

    @NotNull
    private PoolType poolType;

    /** Required when poolType is FIXED_RESERVE. */
    private String designatedReserveHospitalId;

    @Size(max = 500)
    private String reason;
}
