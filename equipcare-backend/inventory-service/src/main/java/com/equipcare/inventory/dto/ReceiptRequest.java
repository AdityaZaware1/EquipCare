package com.equipcare.inventory.dto;

import com.equipcare.inventory.enums.ReceivingCondition;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Body of POST /api/inventory/transfers/{transferId}/receipt (destination Hospital Manager). */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReceiptRequest {

    /** true = confirm receipt, false = reject the delivery. */
    @NotNull
    private Boolean accept;

    /** Optional. Empty = GOOD when accepted, DAMAGED when rejected. */
    private ReceivingCondition receivingCondition;

    @Size(max = 1000)
    private String notes;
}
