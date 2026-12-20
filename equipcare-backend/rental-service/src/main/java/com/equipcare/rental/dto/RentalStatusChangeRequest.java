package com.equipcare.rental.dto;

import com.equipcare.rental.enums.RentalStatusAction;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Body sent to inventory-service: POST /api/inventory/assets/{assetId}/rental-status. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RentalStatusChangeRequest {

    private RentalStatusAction action;
    /** The rental request / rental / return id, written into the asset history. */
    private String referenceId;
    /** Only for MARK_RETURNED: the condition seen on receipt (EXCELLENT / GOOD / NEEDS_REPAIR / DAMAGED). */
    private String condition;
}
