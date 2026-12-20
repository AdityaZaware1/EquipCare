package com.equipcare.inventory.dto;

import com.equipcare.inventory.enums.AssetCondition;
import com.equipcare.inventory.enums.RentalStatusAction;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Body of POST /api/inventory/assets/{assetId}/rental-status (sent by rental-service). */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RentalStatusRequest {

    @NotNull
    private RentalStatusAction action;

    /** The rental request / rental / return id (RR-000001, RNT-000001, RET-000001), written into the asset history. */
    @Size(max = 150)
    private String referenceId;

    /** Optional, only used by MARK_RETURNED: the condition the Hospital Manager saw on receipt. */
    private AssetCondition condition;

    /** Phase 5 callers send only the action and the reference. */
    public RentalStatusRequest(RentalStatusAction action, String referenceId) {
        this.action = action;
        this.referenceId = referenceId;
    }
}
