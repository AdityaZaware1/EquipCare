package com.equipcare.inventory.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** The short asset information shown inside a transfer. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TransferAssetSummary {

    private String assetId;
    private String serialNumber;
    private String equipmentName;
}
