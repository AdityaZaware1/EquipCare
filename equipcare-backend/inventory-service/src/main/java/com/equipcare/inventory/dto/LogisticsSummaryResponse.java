package com.equipcare.inventory.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

/** Answer of GET /api/inventory/dashboard/logistics-summary: transfer counts per status + the latest transfers. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LogisticsSummaryResponse {

    private long pendingLogistics;
    private long pickupScheduled;
    private long inTransit;
    private long deliveredAwaitingReceipt;
    private long exceptions;
    private List<TransferResponse> recentTransfers;
}
