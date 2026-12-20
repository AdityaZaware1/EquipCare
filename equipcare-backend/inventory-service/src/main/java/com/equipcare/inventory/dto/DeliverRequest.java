package com.equipcare.inventory.dto;

import com.equipcare.inventory.enums.ReceivingCondition;
import jakarta.validation.constraints.DecimalMin;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/** Body of POST /api/inventory/transfers/{transferId}/deliver. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DeliverRequest {

    /** Optional. Empty = GOOD. */
    private ReceivingCondition deliveryCondition;

    /** Optional, 0 or more. More than 0 creates a TRANSPORTATION expense. */
    @DecimalMin("0")
    private BigDecimal transportCost;
}
