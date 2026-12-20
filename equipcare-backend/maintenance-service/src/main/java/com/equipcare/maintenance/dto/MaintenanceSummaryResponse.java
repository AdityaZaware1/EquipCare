package com.equipcare.maintenance.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** GET /api/maintenance/dashboard/maintenance-summary. readiness is null when inventory-service cannot be reached. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MaintenanceSummaryResponse {

    private long openTickets;
    private long inProgressTickets;
    private long completedThisMonth;
    private long recordsThisMonth;
    private ReadinessSummary readiness;
}
