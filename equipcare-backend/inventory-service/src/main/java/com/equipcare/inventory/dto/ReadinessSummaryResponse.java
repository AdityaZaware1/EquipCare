package com.equipcare.inventory.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Counts for the readiness KPI cards (GET /api/inventory/readiness/summary). Retired and lost assets are not counted. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReadinessSummaryResponse {

    private long blocked;
    private long maintenanceDue;
    private long calibrationOverdue;
    private long calibrationDueSoon;
    private long inspectionPending;
    private long quarantined;
    private long sanitizationPending;
    private long cleared;
}
