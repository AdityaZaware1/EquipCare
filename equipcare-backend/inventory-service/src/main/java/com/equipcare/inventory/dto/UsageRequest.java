package com.equipcare.inventory.dto;

import com.equipcare.inventory.enums.UsageAction;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Body of POST /api/inventory/assets/{assetId}/usage (Hospital Manager only). */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UsageRequest {

    @NotNull
    private UsageAction action;

    /** Required for START_USE (where the device is used). Optional for the release actions. */
    @Size(max = 150)
    private String wardLocation;

    @Size(max = 500)
    private String notes;
}
