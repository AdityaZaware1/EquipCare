package com.equipcare.rental.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** The part of inventory's AssetResponse we read after RESERVE / RELEASE (other fields are ignored). */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AssetStatusSummary {

    private String assetId;
    private String operationalStatus;
}
