package com.equipcare.inventory.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

/** Answer of GET /api/inventory/requests/{requestId}/eligible-stock. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EligibleStockResponse {

    private String requestId;
    private int remainingQuantity;
    /** Eligible assets over all sources. */
    private int totalEligible;
    /** Central warehouse first, then hospitals by distance from the central warehouse. */
    private List<EligibleStockSource> sources;
}
