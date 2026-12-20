package com.equipcare.maintenance.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Readiness counts from inventory-service: GET /api/inventory/readiness/summary. */
@JsonIgnoreProperties(ignoreUnknown = true)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReadinessSummary {

    private long blocked;
    private long maintenanceDue;
    private long calibrationOverdue;
    private long calibrationDueSoon;
    private long inspectionPending;
    private long quarantined;
    private long sanitizationPending;
    private long cleared;
}
