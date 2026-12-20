package com.equipcare.maintenance.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * The fields of inventory-service's rental-pool asset view that we need. Renters may not read the full
 * asset (GET /assets/{id}), but they may read this one.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RentalPoolAssetSummary {

    private String assetId;
    private String modelName;
    private String serialNumber;
    private String hospitalId;
    private String operationalStatus;
}
