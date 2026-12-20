package com.equipcare.inventory.dto;

import com.equipcare.inventory.enums.AssetCondition;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

/** Body of PUT /api/inventory/assets/{assetId}: the few details the Inventory Manager may correct. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateAssetRequest {

    @Size(max = 150)
    private String locationLabel;

    @NotNull
    private AssetCondition condition;

    @Size(max = 150)
    private String supplierName;

    @Size(max = 150)
    private String invoiceReference;

    private LocalDate warrantyExpiryDate;
}
